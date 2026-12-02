## Uni.combine

### P

Ich hab noch Anschlussfragen zu `Uni.combine`.

Hier sind zwei Klassen. Beide feuern Requests mit mehreren
Solr-Clients. Sie verteilen die Aufgaben aber unterschiedlich auf die
Schritte 1 (erzeugen der Unis bzw. Abfeuern) und 3 (Uni.combine). Mir
geht es darum zu verstehen, welche Variante besser hinsichtlich
Asynchronizität und Parallelität ist. Ich würde vermuten, die erste
Variante, die in Schritt 1 möglichst wenig nach dem Abfeuern der
Requests macht.


Wichtig ist, dass die zurückgelieferten Solr-Dokumente je Collection
auf besondere Weise ins Zielformat transformiert werden (je andere
Solr Fields usw.). Deswegen liefert die `SolrClientRegistry` nicht nur
ein Paar aus Client und resourceId, sondern aus Client und einem
komplexen Configurationsobject (SolrConfigMapping.Collection abrufbar
durch `ResourceTarget.config()`) das auch die `resourceId`
enthält. Deswegen ist in Variante 1 das Mitschleppen dieses Objekts in
einem Mutiny-Tupel (Tuple2) nötig.

Bei Variante 1 weiß ich aber nicht, wie und wo sich die
Fehlerbehandlung `.onFailure.recoverWith(...)` einbauen lässt.

Und wo sollte `.onEmit(managedExecutor)` am besten stehen?


```Java
package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.mockdel.resource.ResourceType;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.tuples.Tuple2;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.util.NamedList;
import org.eclipse.microprofile.context.ManagedExecutor;

@ApplicationScoped
public class SolrSearchRetrieve1 implements SearchRetrieveProvider {

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	@Inject
	SolrClientRegistry clients;

	public Uni<List<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query, String ignored) {

		List<SolrClientRegistry.ResourceTarget> targets = clients.getEndpointDescriptionSources();

		// 1. trigger request to all Solr targets
		List<Uni<Tuple2<NamedList<Object>, SolrConfigMapping.Collection>>> unis = targets.stream()
				.map(target -> {
					QueryRequest request = new QueryRequest(toSolr(query, target.config()));
					return Uni.createFrom()
							.completionStage(() -> target.client()
									.requestAsync(request, target.config().name()))
							.map(t -> Tuple2.of(t, target.config()))
							.emitOn(managedExecutor);
				})
				.toList();
		// 2. handle edge cases
		if (unis.isEmpty()) {
			return Uni.createFrom().item(List.of());
		}
		// 3. combine all Unis concurrently and flatten the result
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(tuple -> (Tuple2<NamedList<Object>, SolrConfigMapping.Collection>) tuple)
						.map(t -> t.mapItem1(QueryResponse::new))
						.map(t -> transformResponse(t.getItem1(), t.getItem2()))
						.flatMap(List::stream)
						.toList());
	}

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected List<ResourceType> transformResponse(QueryResponse response, SolrConfigMapping.Collection collection) {
		// TODO
		return List.of();
	}

	protected SolrQuery toSolr(CQLQueryParser.CQLQuery cql, SolrConfigMapping.Collection collection) {
		// TODO
		return new SolrQuery("*:*");
	}
}
```


```Java
package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.eclipse.microprofile.context.ManagedExecutor;

@ApplicationScoped
public class SolrSearchRetrieve2 implements SearchRetrieveProvider {

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	@Inject
	SolrClientRegistry clients;

	public Uni<List<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query, String ignored) {

		List<SolrClientRegistry.ResourceTarget> targets = clients.getEndpointDescriptionSources();

		// 1. trigger request to all Solr targets
		List<Uni<List<ResourceType>>> unis = targets.stream()
				.map(target -> {
					QueryRequest request = new QueryRequest(toSolr(query, target.config()));
					return Uni.createFrom()
							.completionStage(() -> target.client()
									.requestAsync(request, target.config().name()))
							.emitOn(managedExecutor)
							.map(QueryResponse::new)
							.map(r -> transformResponse(r, target.config()))
							.onFailure()
							.recoverWithItem(e -> {
								target.config().resources().forEach(resourceId -> {
									diagnosticContext.add(diagnosticMapper.map(resourceId, e));
								});
								return List.of();
							});
				})
				.toList();
		// 2. handle edge cases
		if (unis.isEmpty()) {
			return Uni.createFrom().item(List.of());
		}
		// 3. combine all Unis concurrently and flatten the result
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(result -> (List<ResourceType>) result)
						.flatMap(List::stream)
						.toList());
	}

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected List<ResourceType> transformResponse(QueryResponse response, SolrConfigMapping.Collection collection) {
		// TODO
		return List.of();
	}

	protected SolrQuery toSolr(CQLQueryParser.CQLQuery cql, SolrConfigMapping.Collection collection) {
		// TODO
		return new SolrQuery("*:*");
	}
}
```


### Antwort

SolrSearchRetrieve2 ist die deutlich bessere Wahl – sowohl für die Parallelität als auch für die Fehlerbehandlung und Lesbarkeit.
Deine Intuition („in Schritt 1 möglichst wenig tun“) trügt hier leicht, weil ein Uni in Mutiny lazy ist und eine Pipeline beschreibt, keine sofortige Ausführung auf demselben Thread.

1. Warum SolrSearchRetrieve2 besser parallelisiert

• In Variante 2: Jedes einzelne Uni in der Liste unis enthält seine eigene vollständige Verarbeitungspipeline (QueryResponse::new -> transformResponse(...)). Wenn Uni.combine().all() startet, laufen alle Solr-Requests und deren CPU-intensive XML/JAXB-Transformationen parallel auf den Threads des ManagedExecutor, sobald die jeweilige Antwort eintrifft.
• In Variante 1: Uni.combine().all().with(...) wartet zuerst, bis auch der allerlangsamste Solr-Server geantwortet hat, und führt dann QueryResponse::new und transformResponse(...) sequenziell auf einem einzigen Thread für alle Collections nacheinander aus. Außerdem brauchst du das unhandliche Tuple2 und unsichere Type-Casts.

2. Wo .emitOn(managedExecutor) stehen muss

In SolrSearchRetrieve2 steht .emitOn(managedExecutor) genau an der richtigen Stelle – direkt nach .completionStage(...) und vor allen .map(...)- und .onFailure()-Schritten:
java
return Uni.createFrom()
        .completionStage(() -> target.client().requestAsync(request, target.config().name()))
        .emitOn(managedExecutor) // <--- HIER: Wechselt sofort vom SolrJ-Thread auf den Quarkus-Thread
        .map(QueryResponse::new) // Läuft bereits parallel auf dem ManagedExecutor
        .map(r -> transformResponse(r, target.config())) // Läuft ebenfalls auf dem ManagedExecutor
        .onFailure().recoverWithItem(e -> { ... }); // Hat sicheren Zugriff auf SRUDiagnosticContext
Verwende Code mit Vorsicht.
Warum diese Reihenfolge entscheidend ist:
1. Alles vor .emitOn(...) wird vom SolrJ-Netzwerkthread abgeschlossen.
2. .emitOn(managedExecutor) schaltet für alle nachfolgenden Operatoren in dieser Kette auf einen Thread aus dem ManagedExecutor-Pool um.
3. Dadurch laufen QueryResponse::new, transformResponse und der .onFailure()-Block (mit dem Zugriff auf deinen @RequestScoped SRUDiagnosticContext) garantiert auf einem Thread, auf dem der CDI-Request-Kontext aktiv ist.
(In Variante 1 stand .emitOn(managedExecutor) dagegen erst hinter .map(t -> Tuple2.of(...)), was dort aber noch unkritisch war, solange Tuple2.of nicht auf RequestScoped-Beans zugriff).

3. Wie Fehlerbehandlung in Variante 1 aussehen müsste (und warum sie unpraktisch ist)

Falls du Variante 1 dennoch bauen wolltest, müsstest du den Fehler vor dem Uni.combine() im einzelnen Uni abfangen (sonst bricht Uni.combine().all() bei der ersten Exception sofort den gesamten Request ab) und einen leeren Dummy-Wert in das Tupel packen:
java
// Unschöner Workaround in Variante 1:
.onFailure().recoverWithItem(e -> {
    target.config().resources().forEach(id -> diagnosticContext.add(diagnosticMapper.map(id, e)));
    return Tuple2.of(new NamedList<>(), target.config()); // Leere NamedList als Dummy nötig!
})
Verwende Code mit Vorsicht.
Da SolrSearchRetrieve2 direkt List<ResourceType> als Ergebnis-Typ der Pipeline hat, ist List.of() der viel natürlichere und sauberere Fallback-Wert.

Zusammenfassung & kleiner Optimierungs-Tipp für Variante 2

Bleib bei SolrSearchRetrieve2. Du kannst die beiden .map(...)-Aufrufe der Übersichtlichkeit halber sogar noch zusammenfassen, und den unchecked-Cast in .with(...) durch Uni.join().all(unis).andCollectFailures() oder ein typsicheres Mapping sauber halten:
java
List<Uni<List<ResourceType>>> unis = targets.stream()
        .map(target -> executeSingleTarget(query, target))
        .toList();

if (unis.isEmpty()) {
    return Uni.createFrom().item(List.of());
}

return Uni.combine().all().unis(unis)
        .with(results -> results.stream()
                .flatMap(list -> ((List<ResourceType>) list).stream())
                .toList());
Verwende Code mit Vorsicht.
(Wenn du das executeSingleTarget(query, target) in eine eigene private Methode auslagerst, wird asyncBasicSearch extrem kurz und gut lesbar).
Möchtest du noch prüfen, wie du ein Timeout pro Solr-Target (.ifNoItem().after(Duration.ofSeconds(...)).fail()) in executeSingleTarget einbaust, damit ein hängender Solr-Knoten nicht den gesamten FCS-Request blockiert?


## Streaming

Mein Aggregator hat jetzt die Methoden `search1` und
`search2`. Verstehe ich den Unterschied richtig so: Während `search1`
alle Treffer in einer Ausgabe versammelt, kann man mit `search2` einen
streamenden Service bauen, der bei jeder Treffer-Rückgabe aus einem
Backend eine Antwort mit einem Treffer-Batch an der FCS-Aggregator
emittiert?  `search1` sollte deswegen `collect` heißen, und `search`
besser `stream`? Oder verstehe ich da etwas falsch?


```Java
	@Inject
	@All
	List<SearchRetrieveProvider> searchRetrieveProviders;


   public Uni<JAXBElement<SearchRetrieveResponseDefinition>> search1(
			String rawQuery, String queryType, String version) {

		Query<?> query = parse(queryType, version, rawQuery);

		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			return Multi.createFrom()
					.iterable(searchRetrieveProviders)
					.onItem()
					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
					.collect()
					.asList()
					.map(results -> results.stream()
							.map(result -> (List<ResourceType>) result)
							.flatMap(List::stream)
							.toList())
					.map(resources -> toXml(resources, cqlQuery));
		} else {
			LOG.debugf("query type %s requested", queryType);
			return emptyResult(query);
		}
	}

	public Multi<JAXBElement<SearchRetrieveResponseDefinition>> search2(
			String rawQuery, String queryType, String version) {

		Query<?> query = parse(queryType, version, rawQuery);

		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			return Multi.createFrom()
					.iterable(searchRetrieveProviders)
					.onItem()
					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
					.map(resources -> toXml(resources, cqlQuery));
		} else {
			LOG.debugf("query type %s requested", queryType);
			return emptyResult(query).toMulti();
		}
	}
```

### Antwort

Ja, dein Verständnis von search1 (Sammeln/Aggregieren) vs. search2 (Streamen) ist völlig richtig.
Technisch beschreibt deine Namensidee (collect vs. stream) exakt das Verhalten der beiden Mutiny-Typen Uni und Multi. Für die konkrete SRU- / Clarin-FCS-Schnittstelle gibt es dabei aber einen wichtigen Haken bei search2:

1. Was search1 und search2 technisch tun

• search1 (Uni<JAXBElement<SearchRetrieveResponseDefinition>>): Wartet, bis alle Backends geantwortet haben, fasst alle Treffer in einem einzigen <searchRetrieveResponse>-XML-Dokument zusammen und sendet dieses an den Client.
• search2 (Multi<JAXBElement<SearchRetrieveResponseDefinition>>): Sendet jedes Mal, wenn ein Backend einen Batch (List<ResourceType>) liefert, sofort ein eigenes, separates <searchRetrieveResponse>-XML-Dokument über die HTTP-Leitung.



2. Der Haken für SRU / Clarin FCS bei search2

Das klassische SRU-Protokoll (1.2 / 2.0) und der Clarin FCS-Aggregator erwarten als Antwort auf einen searchRetrieve-Request genau ein wohlgeformtes XML-Wurzelelement (<sru:searchRetrieveResponse>).
• Wenn search2 mehrere JAXBElement<SearchRetrieveResponseDefinition> emittiert, schreibt quarkus-rest-jaxb mehrere komplette XML-Dokumente (inklusive <?xml ...?>-Header und Root-Tag) direkt hintereinander in denselben HTTP-Response-Stream.
• Ein Standard-XML-Parser (wie der im Clarin FCS-Aggregator) bricht beim zweiten <sru:searchRetrieveResponse> sofort mit einem XML-Syntaxfehler („Content is not allowed in trailing section“) ab.
• Zudem würde dein SruDiagnosticsWriterInterceptor bei jedem einzelnen emittierten Element erneut feuern und die bisher gesammelten Diagnostiken mehrfach ausgeben.
(Echtes Streaming mit Multi nutzt man in Quarkus typischerweise für Server-Sent Events (text/event-stream), NDJSON (application/x-ndjson) oder reaktive JSON-Arrays – nicht für klassische XML-SOAP/SRU-Antworten.)


3. Namensgebung & Empfehlung

Für dein internes API-Design ist die Unterscheidung trotzdem super klar:
• Für deinen SRU-Endpoint: Nutze search1 (benenne sie z. B. search oder searchCollect). Nur so entsteht ein valides, einzelnes SRU-XML-Dokument mit korrekter Gesamttrefferzahl (<numberOfRecords>) und einmaligem <diagnostics>-Block.
• Falls du search2 behalten möchtest (z. B. für einen eigenen, internen Monitoring- oder NDJSON/SSE-Endpunkt): Benenne sie wie vorgeschlagen stream (z. B. streamBatches).

Kleiner Code-Hinweis zu search1

In deinem Code-Snippet für search1 hast du noch den Cast .map(result -> (List<ResourceType>) result). Wenn provider.asyncBasicSearch(cqlQuery) bereits typsicher Multi<List<ResourceType>> (oder Multi<SearchBatch>) zurückgibt, kannst du diesen Cast komplett weglassen:



Weil alle Treffer in einem `<sruResponse:records>` Element drin stehen, müssten also beim Streamen ein gesendeter Batch eine Sequenz von `<sruResponse:record>` enthalten? - Was bei meiner Architektur spricht jetzt eigentlich am meisten gegen Streaming? Ist es die Verwendung von JAXB?

Ja, genau das. Beim echten XML-Streaming müsstest du das öffnende <sruResponse:searchRetrieveResponse> und <sruResponse:records> vorab herausschreiben, dann für jeden eintreffenden Batch einzelne <sruResponse:record>-Fragmente flushen, und ganz am Ende </sruResponse:records>, die <sruResponse:diagnostics> und </sruResponse:searchRetrieveResponse> schließen.
Es sind vor allem zwei Dinge, die in deiner Architektur gegen Streaming sprechen – eines davon ist JAXB, das andere ist das SRU-Protokoll selbst:

1. JAXB (quarkus-rest-jaxb) ist ein Objektbaum-Marshaller

JAXB ist für das Serialisieren vollständiger, geschlossener Objektbäume (JAXBElement<SearchRetrieveResponseDefinition>) gebaut, nicht für fragmentiertes XML-Streaming.
• Wenn du ein Multi<T> an quarkus-rest-jaxb übergibst, weiß JAXB nicht, dass das erste Element den XML-Header und öffnende Wrapper-Tags schreiben soll und die folgenden Elemente nur noch innere <record>-Tags sein dürfen. Stattdessen marshallt JAXB jedes emittierte Objekt als eigenständiges, komplettes XML-Dokument.
• Für echtes XML-Fragment-Streaming müsstest du JAXB im Response-Writer umgehen und manuell mit StAX (XMLStreamWriter) arbeiten (was aber viel Boilerplate-Code bedeutet).

2. Das SRU-Protokoll verlangt Header-Daten vor den Records

Selbst wenn du StAX nutzen würdest, macht die SRU-Spezifikation (1.2 und 2.0) echtes Streaming fast unmöglich, weil die XML-Reihenfolge fest vorgeschrieben ist:
1. Ganz oben in der XML-Antwort (noch vor <sruResponse:records>) steht <sruResponse:numberOfRecords> – also die Gesamtsumme aller Treffer über alle Backends hinweg. Diese Zahl kennst du aber erst, wenn auch das allerletzte Backend geantwortet hat.
2. Ganz unten (nach </sruResponse:records>) steht <sruResponse:diagnostics>. Immerhin das würde zu einem Stream passen, weil deine nicht-fatalen Fehler aus SRUDiagnosticContext erst am Ende feststehen.
3. Pagination & Sortierung: Da in SRU jeder <record> eine fortlaufende <recordPosition> (1, 2, 3…) hat und der Client per startRecord blättert, müssen die Batches ohnehin zuerst gesammelt und deterministisch sortiert werden.

Fazit für deine Architektur

Dein aktuelles Setup (Multi zum parallelen Einsammeln der Backends -> .collect().asList() -> ein Uni<JAXBElement<...>> für JAXB) ist genau die richtige Balance:
• Intern maximal reaktiv & parallel: Deine Solr- und OpenSearch-Requests laufen nicht-blockierend und gleichzeitig über Multi.
• Nach außen 100 % SRU- und JAXB-konform: Sobald alle Backends fertig sind, baust du einmalig das vollständige SearchRetrieveResponseDefinition-Objekt mit korrekter Gesamtzahl, sortierten Records und gesammelten Diagnostiken, und überlässt quarkus-rest-jaxb die saubere Serialisierung.
(In der Praxis sind die Trefferlisten pro FCS-Request durch maximumRecords meist ohnehin recht klein – typischerweise 10 bis 250 Treffer –, sodass das Halten im Speicher bis zum Marshalling keinerlei Performance-Problem darstellt.)



### P

Danke. Ich sehe noch eine Schwierigkeit, wenn die einzelnen Search-Provider jetzt Multi<SearchBatch> zurückgeben, und zwar bei ihrer Fehlerbehandlung. In der `.onFailure().recoverWith( ...) wurde nach Hinzufügen der Diagnostik bisher eine leere Liste zurückgegeben. Jetzt muss ich also beim Einsammeln der Search-Batches diejenigen, mit leerer Liste einfach fallen lassen. Oder übersehe ich da etwas? Natürlich hab ich eine statische empty()-Methode in das SearchBatch Record eingebaut, die leere Batches konstruiert.

### A

Du hast das Prinzip genau richtig erkannt – und mit Mutiny geht es sogar noch einen Schritt sauberer.
Du hast hier zwei Optionen, je nachdem, wie du die Fehlerbehandlung im Provider formulierst:

Option 1: Deine Lösung mit SearchBatch.empty() (Funktioniert sofort)

Wenn dein Provider im Fehlerfall SearchBatch.empty() (mit totalHits = 0, records = List.of() und einem leeren sortKey) zurückgibt, passiert beim Einsammeln und Paginieren im Aggregator überhaupt nichts Negatives:
• totalHits addiert + 0 zur Gesamtsumme.
• records().stream() liefert 0 Elemente beim flatMap.
• Du musst die leeren Batches nicht einmal zwingend vorher herausfiltern (wobei ein .filter(batch -> !batch.isEmpty()) natürlich trotzdem sauber ist).

Option 2: Noch idiomatischer in Mutiny – .recoverWithCompletion()

Statt ein künstliches SearchBatch.empty()-Objekt zu bauen, das später wieder ignoriert werden muss, kannst du das Teil-Multi des fehlgeschlagenen Targets im Fehlerfall einfach ohne Item abschließen (als leeren Stream).
In Mutiny nutzt du dafür .onFailure().recoverWithCompletion() (auf einem Multi) bzw. wandelt dein Uni<SearchBatch> zuerst in ein Multi<SearchBatch> um:
java
private Multi<SearchBatch> executeSingleTarget(CQLQueryParser.CQLQuery query, SolrClientRegistry.ResourceTarget target) {
    QueryRequest request = new QueryRequest(toSolr(query, target.config()));
    String pid = target.config().pid();

    return Uni.createFrom()
            .completionStage(() -> target.client().requestAsync(request, target.config().name()))
            .emitOn(managedExecutor)
            .map(QueryResponse::new)
            .map(response -> {
                long totalHits = response.getResults() != null ? response.getResults().getNumFound() : 0L;
                List<ResourceType> records = transformResponse(response, target.config());
                return new SearchBatch(pid, totalHits, records);
            })
            // 1. Uni<SearchBatch> in Multi<SearchBatch> umwandeln (0 oder 1 Element)
            .toMulti()
            // 2. Bei Fehler: Diagnostik merken und diesen Teil-Stream einfach leer beenden!
            .onFailure().recoverWithCompletion(e -> {
                target.config().resources().forEach(resourceId ->
                    diagnosticContext.add(diagnosticMapper.map(resourceId, e))
                );
            });
}
Verwende Code mit Vorsicht.
(In deinem SolrSearchRetrieve rufst du dann .onItem().transformToMultiAndMerge(target -> executeSingleTarget(query, target)) auf.)

Warum Option 2 so elegant ist

• Kein Dummy-Objekt nötig: Es fließt erst gar kein leeres SearchBatch.empty() durch deinen Aggregator, das du auf null-Werte beim sortKey prüfen oder herausfiltern müsstest.
• Echter Fehler vs. 0 Treffer bleibt unterscheidbar: Ein erfolgreiches Backend, das regulär 0 Treffer gefunden hat, liefert ein echtes SearchBatch(pid, 0L, List.of()). Ein abgestürztes Backend liefert gar kein Batch-Objekt, sondern hinterlässt seine Spur ausschließlich im SRUDiagnosticContext.
Möchtest du, dass wir noch kurz schauen, wie du die Unterscheidung zwischen „alle Backends fehlgeschlagen“ und „0 Treffer gefunden“ in der SRU-Response abbildest, oder passt die Fehlerbehandlung für dich so?
KI-Antworten können Fehler enthalten. Weitere Informationen

Option 2 ist super-elegant, kompiliert aber nicht. In Mutiny, Version 3.3.0, liefert `.toMulti().onFailure()` ein MultiOnFailure, das zwar eine `recoverWithCompletion()`-Methode hat, die aber keine Argumente entgegennimmt. Vielleicht die Methode `invoke`?

Du hast völlig recht – in Mutiny nimmt MultiOnFailure.recoverWithCompletion() keinen Consumer entgegen (im Gegensatz zu recoverWithItem(Function)).
Deine Vermutung ist exakt richtig: Du schaltest .onFailure().invoke(...) für den Seiteneffekt (das Hinzufügen zum SRUDiagnosticContext) direkt vor .onFailure().recoverWithCompletion():
java
            .toMulti()
            .onFailure().invoke(e -> {
                target.config().resources().forEach(resourceId ->
                    diagnosticContext.add(diagnosticMapper.map(resourceId, e))
                );
            })
            .onFailure().recoverWithCompletion();
Verwende Code mit Vorsicht.

Alternativ direkt auf dem Uni (ohne .toMulti() vorab)

Falls du lieber auf dem Uni<SearchBatch> bleibst, bevor es in transformToUniAndMerge geht, funktioniert dort exakt dasselbe Muster mit null (denn ein Uni, das null liefert, wird von onItem().transformToMulti(...) bzw. .toMulti() als leerer Stream ohne Item abgeschlossen):
java
            .onFailure().recoverWithItem(e -> {
                target.config().resources().forEach(resourceId ->
                    diagnosticContext.add(diagnosticMapper.map(resourceId, e))
                );
                return null; // Uni<SearchBatch> mit null -> ergibt bei .toMulti() 0 Items!
            })
            .toMulti();
Verwende Code mit Vorsicht.
Beide Varianten verhalten sich zur Laufzeit identisch – die erste Variante mit .onFailure().invoke(...).onFailure().recoverWithCompletion() kommt ganz ohne null aus und drückt die Absicht am klarsten aus.
KI-Antworten können Fehler enthalten. Weitere Informationen

## Uni und Multi



Verstehe ich `.onFailure().invoke(...).onFailure().recoverWithCompletion()` richtig: Also erst `.onFailure().invoke(...)` für den Seiteneffekt. Weil der Fehler aber danach noch durch die Pipeline propagiert wird, muss noch `.onFailure.recoverWithCompletion()`, um das weitere propagieren zu verhindern?

### Antwort

Ja, genau so funktioniert es. Dein Verständnis der Mutiny-Pipeline ist punktgenau.
Der Ablauf im Fehlerfall sieht Schritt für Schritt so aus:
1. .onFailure().invoke(e -> ...) (Beobachten & Seiteneffekt): Dieser Operator schaut sich die durchfließende Exception nur an, führt deinen Code aus (schreibt in den SRUDiagnosticContext) und reicht dieselbe Exception unverändert an den nächsten Operator weiter.
2. .onFailure().recoverWithCompletion() (Abfangen & Heilen): Dieser Operator fängt die weitergereichte Exception auf, verhindert den Abbruch des Gesamt-Streams und wandelt das Fehler-Signal in ein reguläres Completion-Signal (ohne Item) um.
Für den übergeordneten transformToMultiAndMerge-Stream sieht es danach so aus, als hätte dieses eine Backend einfach 0 Elemente geliefert und sich sauber beendet – während die anderen Backends völlig ungestört weiterlaufen.
Läuft dein Build mit dieser Anpassung jetzt sauber durch, oder gibt es noch eine Stelle in deiner Pipeline, an der wir feinschleifen können?
KI-Antworten können Fehler enthalten. Weitere Informationen

Ja, läuft sauber. Noch zum Verständnis: Wir stellen also `executeSingle(...)` von Uni auf Multi um, weil Uni immer ein Item liefern muss, während Multi eine Sequenz von Items liefert, und hier im Fehlerfall eine Sequenz der Länge 0, sonst 1. Und `transformToMultiAndMerge` führt diese Sequenzen wieder in einer  zusammen (wie abflachen).

Exakt so ist es. Du hast das konzeptionelle Modell von Mutiny damit komplett durchdrungen:
• Uni<T> repräsentiert genau 1 zukünftiges Ereignis (entweder 1 Item – auch wenn dieses Item null sein darf – oder 1 Fehler). Es gibt bei Uni kein „ich bin fertig, ohne etwas geliefert zu haben“.
• Multi<T> repräsentiert einen Stream von 0 bis N Items, gefolgt von einem Completion- oder Failure-Signal. Dadurch lässt sich der Fehlerfall eines einzelnen Backends ganz natürlich als Stream der Länge 0 (recoverWithCompletion()) ausdrücken, während der Erfolgsfall ein Stream der Länge 1 ist.
• transformToMultiAndMerge(...) ist das exakte reaktive Gegenstück zu Stream.flatMap(...) – nur eben asynchron und parallel: Es abonniert alle erzeugten Teil-Multis gleichzeitig und führt deren einzelne Elemente (SearchBatch) in einem einzigen flachen Ausgangs-Multi<SearchBatch> zusammen.
Damit hast du eine hochgradig idiomatische, typsichere und vollständig nicht-blockierende Architektur für deinen Quarkus-SRU/FCS-Service gebaut.

## Testing

### P

...

### A

Beim Testen von Mutiny-Pipelines bricht man sich oft einen ab, wenn man versucht, CompletableFutures manuell zu synchronisieren oder mit Thread.sleep() zu arbeiten.
Mutiny bringt dafür eigene, extrem komfortable Test-Werkzeuge mit: UniAssertSubscriber und AssertSubscriber. Damit kannst du asynchrone Pipelines deterministisch und lesbar testen.
Hier sind die drei wichtigsten Test-Ebenen für deine Architektur:

1. Reines Unit-Testing von Uni und Multi (Ohne Quarkus-Start)

Für deine Adapter (SolrSearchRetrieve) oder den Aggregator brauchst du nicht zwingend @QuarkusTest. Du kannst Mocks (mit Mockito) nutzen und das Uni bzw. Multi mit .subscribe().withSubscriber(...) prüfen.

Testen eines Uni mit UniAssertSubscriber

java
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class FederatedSearchAggregatorTest {

    @Test
    void testSearchCollectsResultsAndDiagnostics() {
        // 1. Setup (Mocks für Provider & SRUDiagnosticContext)
        SRUDiagnosticContext diagContext = new SRUDiagnosticContext();
        // ... Aggregator mit Test-Providern verdrahten ...

        // 2. Pipeline ausführen und Subscriber anhängen
        UniAssertSubscriber<JAXBElement<SearchRetrieveResponseDefinition>> subscriber = aggregator
                .search("test", "cql", "2.0", 1, 10)
                .subscribe().withSubscriber(UniAssertSubscriber.create());

        // 3. Synchron auf das Ergebnis warten (mit Timeout, damit Tests nie hängen)
        JAXBElement<SearchRetrieveResponseDefinition> response = subscriber
                .awaitItem(Duration.ofSeconds(5))
                .getItem();

        // 4. Assertions
        assertNotNull(response);
        assertEquals(1, diagContext.getDiagnostics().size());
    }
}
Verwende Code mit Vorsicht.
• Wichtiger Tipp: Nutze in Unit-Tests für managedExecutor einfach Runnable::run (oder Executors.newSingleThreadExecutor()). Da ManagedExecutor das Interface Executor erweitert, kannst du im Unit-Test per Mockito oder Konstruktor einen direkten Executor übergeben, sodass kein echter Thread-Pool nötig ist.

Testen eines Multi mit AssertSubscriber

Wenn du SolrSearchRetrieve.search(...) direkt testest (das ein Multi<SearchBatch> liefert), nutzt du AssertSubscriber.create(long request) (das Argument gibt an, wie viele Elemente initial angefordert werden – z. B. 10):
java
@Test
void testPartialFailureEmitsOnlySuccessfulBatches() {
    // Szenario: Target A liefert 5 Treffer, Target B wirft eine Exception
    AssertSubscriber<SearchBatch> subscriber = solrSearchRetrieve
            .search(cqlQuery, "context")
            .subscribe().withSubscriber(AssertSubscriber.create(10));

    // Wartet, bis der Stream regulär abgeschlossen ist (Completion-Signal!)
    List<SearchBatch> batches = subscriber
            .awaitCompletion(Duration.ofSeconds(5))
            .getItems();

    // Target B hat per recoverWithCompletion() 0 Items geliefert, Target A 1 Batch
    assertEquals(1, batches.size());
    assertEquals(5L, batches.get(0).totalHits());
    // Und im DiagnosticContext liegt der Fehler von Target B
    assertTrue(diagContext.hasDiagnostics());
}
Verwende Code mit Vorsicht.

2. Integrationstest mit @QuarkusTest und @RequestScoped

Sobald du das Zusammenspiel aus @RequestScoped SRUDiagnosticContext, ManagedExecutor und deinem SruDiagnosticsWriterInterceptor testen willst, lohnt sich ein echter @QuarkusTest (z. B. mit REST Assured).
Da SolrHttpClient HTTP spricht, kannst du in @QuarkusTest entweder:
• WireMock (io.quarkiverse.wiremock:quarkus-wiremock) nutzen, um zwei simulierte Solr-Instanzen (eine antwortet mit validem Solr-JSON/XML, die andere mit HTTP 500 oder Timeout) aufzusetzen.
• Oder SolrClientRegistry per @InjectMock (aus quarkus-junit5-mockito) austauschen, sodass sie auf gemockte Http2SolrClient-Instanzen zeigt.
java
@QuarkusTest
class SruEndpointIntegrationTest {

    @Test
    void testSruSearchRetrieveWithPartialBackendError() {
        // REST Assured ruft den echten Quarkus-Endpoint auf -> triggert JAXB + WriterInterceptor!
        given()
            .queryParam("operation", "searchRetrieve")
            .queryParam("version", "2.0")
            .queryParam("query", "text = Test")
        .when()
            .get("/sru")
        .then()
            .statusCode(200)
            .contentType("application/xml")
            // Prüfen, ob sowohl Treffer als auch <diagnostics> im finalen XML stehen
            .body("searchRetrieveResponse.numberOfRecords", equalTo("5"))
            .body("searchRetrieveResponse.diagnostics.diagnostic.uri", 
                  equalTo("info:srw/diagnostic/1/2"));
    }
}
Verwende Code mit Vorsicht.

Drei goldene Regeln für Mutiny-Tests

1. Niemals .await().indefinitely() ohne Timeout: Nutze in Tests immer .awaitItem(Duration.ofSeconds(5)) oder .awaitCompletion(Duration.ofSeconds(5)). Wenn eine Pipeline durch einen Bug nie abschließt, bricht der Test nach 5 Sekunden sauber ab, statt die CI/CD-Pipeline zu blockieren.
2. Auf awaitFailure() prüfen: Wenn du fatale Fehler testest, die nicht abgefangen werden sollen, prüfe sie mit subscriber.awaitFailure().assertFailedWith(SRUException.class, "erwartete Nachricht").
3. Vermeide Thread.sleep(): AssertSubscriber reagiert ereignisbasiert sofort in der Millisekunde, in der das Completion- oder Item-Signal eintrifft – das hält deine Test-Suite extrem schnell.
Möchtest du, dass ich dir noch ein kurzes Beispiel zeige, wie du ein CompletableFuture von client.requestAsync(...) in Mockito für den erfolgs- und den fehlerhaften Solr-Aufruf sauber stubbst?











# Other Session

## @Dependent

what does it mean that a bean is @Dependent in Quarkus CDI?

In Quarkus CDI (ArC), @Dependent is a pseudo-scope rather than a shared context. A @Dependent bean has no independent lifecycle of its own: a new instance is created for each injection point and is destroyed when its parent (enclosing) bean instance is destroyed.

Key Characteristics

• Tied to the parent lifecycle: Each injection point gets its own instance, and destruction follows the enclosing bean's lifecycle.
• No client proxy: Unlike normal scopes (such as @ApplicationScoped or @RequestScoped), @Dependent beans are injected directly without a client proxy.
• Discovery behavior: In Quarkus, bean classes without a bean-defining annotation are ignored during discovery, unless discovered via a producer or observer method (where the declaring class is treated as @Dependent).
• Testing limitation: Because it is not a normal scope, @Dependent beans cannot be mocked with @QuarkusMock.

Common Usage Examples

• Lightweight helpers or utilities: Small, stateless components injected into other beans where sharing state across injection points is unnecessary.
• Per-injection-point instances: Components that hold state specific to a single parent bean instance rather than a request or application.
• CDI @Decorator beans: Decorators typically use @Dependent as their bean-defining scope.

Related Terms & Alternatives

• Normal scopes: @ApplicationScoped (one shared instance per application with a client proxy) and @RequestScoped (one instance per request).
• Pseudo-scope: @Singleton (one instance per container, without a client proxy, unlike @ApplicationScoped).
See the Quarkus CDI Reference and Quarkus CDI Guide for full details on bean discovery, scopes, and proxies.
If you share what the bean does or how it is injected, I can help you decide whether @Dependent or a scope like @ApplicationScoped or @RequestScoped is a better fit.
Da KI Fehler machen kann, solltest du die Antworten überprüfen Weitere Informationen
+4
• 
Quarkus
Contexts and Dependency Injection
# simplified bean discovery Bean classes that don't have a bean defining annotation are not discovered. This behavior is defined b...
• 
Quarkus
Introduction to Contexts and Dependency Injection (CDI)
* RELEASE ALMANAC. * WORKSHOPS. ... 3. What is it good for? An application developer can focus on the business logic rather than f...
• 
Quarkus
Mocking CDI beans in Quarkus
28.04.2020 — QuarkusMock can be used for any normal scoped CDI bean - the most common of which are @ApplicationScoped and @RequestScoped . This...
Alle anzeigen
        
       
I had to change an application-scoped bean to dependent after adding a type parameter. Otherwise, it does not compile: Declaring class of a managed bean is generic, its scope must be @Dependent: de.ulbms.scdh.search.sru.operations.SearchRetrieve

That compiler error is enforced by the Jakarta CDI specification, which strictly requires any managed bean class with a generic type parameter to use the @Dependent scope. If you actually need SearchRetrieve<T> to behave like an @ApplicationScoped singleton (shared state, lazy proxy, or mockable with @QuarkusMock), you have three clean ways to restore that behavior.

Why CDI Requires @Dependent for Generic Classes

• Type erasure and proxies. Normal scopes like @ApplicationScoped rely on generated client proxies and contextual instance lookups. Because Java erases generic type parameters at runtime, a single generic bean definition cannot safely manage distinct contextual instances (like SearchRetrieve<Book> vs. SearchRetrieve<Article>) under one normal scope.
• No proxy needed for @Dependent. Because @Dependent injects a fresh instance directly into each injection point without a proxy, CDI can resolve the concrete type parameter at compile/build time.

How to Keep @ApplicationScoped Behavior


1. Concrete Subclasses (Best when you have a few known type arguments)

If SearchRetrieve<T> is only used with a handful of concrete types, keep the generic logic in an abstract or unannotated base class and declare @ApplicationScoped subclasses for each type:
java
public abstract class AbstractSearchRetrieve<T> {
    // shared generic logic
}

@ApplicationScoped
public class BookSearchRetrieve extends AbstractSearchRetrieve<Book> {
}
Verwende Code mit Vorsicht.
• Pros: Full @ApplicationScoped lifecycle, client proxies, and @QuarkusMock support.
• Cons: Requires one empty subclass per type parameter.

2. @Produces Methods (Best when types come from external libraries or configuration)

Keep SearchRetrieve<T> as a plain generic class (not a bean itself) and expose @ApplicationScoped instances via producer methods:
java
@ApplicationScoped
public class SearchRetrieveProducer {

    @Produces
    @ApplicationScoped
    public SearchRetrieve<Book> bookSearchRetrieve() {
        return new SearchRetrieve<>(Book.class);
    }
}
Verwende Code mit Vorsicht.
• Pros: Works even if SearchRetrieve<T> cannot be subclassed, and each produced bean gets full @ApplicationScoped semantics.
• Cons: You must explicitly declare a producer method for each parameterized type you inject.

3. Keep @Dependent inside an @ApplicationScoped Parent

If SearchRetrieve<T> is only injected into one @ApplicationScoped service (for example, a REST resource or facade), leaving it as @Dependent often gives you the exact same runtime lifespan:
• Lifecycle inheritance. When an @ApplicationScoped bean injects a @Dependent bean, that @Dependent instance is created once when the parent is initialized and lives for the entire duration of the application.
• Caveat. If multiple @ApplicationScoped beans inject SearchRetrieve<Foo>, each parent gets its own separate instance rather than sharing one global instance.
See the Jakarta CDI Specification (Managed Beans) and the Quarkus CDI Reference for more details on bean types and scopes.
If you tell me:
• How many concrete types replace the type parameter T
• Whether multiple beans inject SearchRetrieve<T> and need to share state
• Whether you need to mock it in tests (@QuarkusMock / @InjectMock)
I can recommend the cleanest pattern for your setup.




# Other session

## Runtime Narrowing / Refactoring

### P

I need kind of Runtime Narrowing in CDI. From a list of injected `QueryParsers<?>`, I have filtered the right one for the incoming query. Using it's parse method, returns `Query<?>` (where the type parameter is garanteed to be the same bound, since `QueryParser<T>#parse(String)` returns `Query<T>`. So, after having parsed the query with the correct parser (which I don't represent the type of in code, for adding and injecting future query parsers), I have a `Query<?>`, where ? is not known. For bean lookup in subsequent processing of the parsed query, I need to pass a concrete query type, not the parametrized `Query<?>`, e.g. CqlQuery (which `implements Query<CqlNode>`). So, how can I dynamically cast an instance to its own type, not the super type `Query<?>`. I did `parsedQuery.getClass().cast(parsedQuery)` which compiles and the all test green. But: It feels kind of weird. What do you say?

### A


I need kind of Runtime Narrowing in CDI. From a list of injected `QueryParsers<?>`, I have filtered the right one for the incoming query. Using it's parse method, returns `Query<?>` (where the type parameter is garanteed to be the same bound, since `QueryParser<T>#parse(String)` returns `Query<T>`. So, after having parsed the query with the correct parser (which I don't represent the type of in code, for adding and injecting future query parsers), I have a `Query<?>`, where ? is not known. For bean lookup in subsequent processing of the parsed query, I need to pass a concrete query type, not the parametrized `Query<?>`, e.g. CqlQuery (which `implements Query<CqlNode>`). So, how can I dynamically cast an instance to its own type, not the super type `Query<?>`. I did `parsedQuery.getClass().cast(parsedQuery)` which compiles and the all test green. But: It feels kind of weird. What do you say?

Your intuition is spot-on: parsedQuery.getClass().cast(parsedQuery) is a no-op at compile time and only works because of how Java's Object#getClass() wildcard capture interacts with generic method inference (like CDI's Instance<T>#select(...)).

Why parsedQuery.getClass().cast(parsedQuery) "works"

In Java, Object#getClass() returns Class<? extends |X|>. When you call .cast(...), the compiler captures that wildcard into a fresh type variable CAP#1, making the expression's static type CAP#1 instead of Query<?>. If you pass that straight into a generic method—such as CDI.current().select((Class) parsedQuery.getClass()) or an overloaded/generic dispatcher—the compiler infers T = CAP#1 instead of Query<?>.
However, if you assign it to a variable, you still have to write Query<?> q = ..., so it doesn't give you CqlQuery as a static type—and if parsedQuery is a CDI client proxy (e.g., @ApplicationScoped), parsedQuery.getClass() returns CqlQuery$Proxy$_$$_WeldClientProxy, not CqlQuery.class, which can break CDI bean lookup!


Cleaner Alternatives in CDI


1. Pass parsedQuery.getClass() directly (or use TypeLiteral) without .cast()

If your goal is programmatic CDI lookup (Instance<QueryHandler<?>>), you don't need .cast(parsedQuery) at all—you only need the Class or Type to select the bean:
java
// If Query instances are plain POJOs (not CDI proxies):
@Inject
Instance<QueryExecutor<?>> executors;

@SuppressWarnings("unchecked")
public <Q extends Query<?>> void execute(Q query) {
    // Still passes Query<?> unless Q is captured via a helper or Class token
}
Verwende Code mit Vorsicht.
Notice the catch: if you just call execute(parsedQuery), Java infers Q = Query<?>, and query.getClass() at runtime is CqlQuery.class, which won't match a bean injected as QueryExecutor<CqlQuery> unless you construct a ParameterizedType or let the Query / QueryParser handle dispatch.

2. Double Dispatch / Visitor or Self-Execution (Best OOP + CDI Fit)

Instead of extracting Query<?> and trying to look up a downstream processor by its runtime class, let the Query (or QueryParser) know how to resolve or invoke its own processor:
java
public interface Query<T> {
    Class<? extends Query<T>> queryType(); // Avoids proxy .getClass() issues
    // OR even cleaner:
    <R> R accept(QueryVisitor<R> visitor);
}
Verwende Code mit Vorsicht.
Or pair each QueryParser with its QueryHandler / QueryProcessor via a CDI Qualifier or strategy interface so you never have to reverse-engineer the concrete type from Query<?> after parsing:
java
public interface QueryPipeline<T, Q extends Query<T>> {
    boolean supports(String rawQuery);
    Q parse(String rawQuery);
    QueryResult execute(Q query);
}
Verwende Code mit Vorsicht.
Inject Instance<QueryPipeline<?, ?>> pipelines, find the supporting one, and run it in one cohesive step—zero casting, zero reflection, and 100% safe for future parsers.

3. Explicit Class<Q> on Query<T> (If you must decouple parsing & lookup)

If parsing and execution must stay in separate beans and you look up handlers via Instance.select(...):
java
public interface Query<T> {
    Class<? extends Query<T>> concreteType();
}

public class CqlQuery implements Query<CqlNode> {
    @Override
    public Class<CqlQuery> concreteType() {
        return CqlQuery.class; // Safe even if wrapped in a CDI proxy
    }
}
Verwende Code mit Vorsicht.
Then write a small capture helper so the compiler binds the concrete type cleanly without .cast():
java
public <Q extends Query<?>> void dispatch(Q query) {
    dispatchTyped(query.concreteType(), query);
}

private <Q extends Query<?>> void dispatchTyped(Class<Q> type, Query<?> raw) {
    Q typedQuery = type.cast(raw);
    // Now 'type' is Class<CqlQuery> and 'typedQuery' is CqlQuery
}
Verwende Code mit Vorsicht.

Summary

• parsedQuery.getClass().cast(parsedQuery) works by accident of wildcard capture (CAP#1) and will break if Query is ever a CDI proxy (WeldClientProxy / ArC subclass).
• If you can keep parsing and execution together, a QueryPipeline strategy eliminates the lookup entirely.
• If they must stay separate, add a concreteType() method on Query and use a private <Q> capture helper instead of getClass().cast(...).
If you share how your downstream CDI bean lookup is structured (e.g., Instance<QueryHandler<CqlQuery>> or event firing via Event<Object>), I can show the exact type-safe wiring for it.


### P

Thanks! 2 seems the best proposal to me. I'm gonna inject the handler to the query parser and will use CDI qualifiers (I'm quite used to using them) to make  the bean manager inject the correct handler. Little hurdle: My CqlQuery is a nested class in CqlParser, so I cannot inject there. When injecting into application-scoped CqlParser and pass it on to the parsed query, the same proxy of the handler would be used for all requests, correct or not? So, how to get a new proxy when instantiating CqlQuery? Or should I put CqlQuery in its own file (unnest) and make it a real bean?

### A

Yes—passing the injected handler proxy from @ApplicationScoped CqlParser into CqlQuery is completely safe and standard in CDI, provided the handler has a normal scope (like @ApplicationScoped or @RequestScoped). You do not need a new proxy per query, and you do not need to make CqlQuery a CDI bean.

How CDI Client Proxies Work Here

A CDI client proxy is stateless—it is just a lightweight smart reference that looks up the active contextual instance on every method call based on the current scope:
• If CqlHandler is @RequestScoped, passing the single proxy reference into every CqlQuery instance will automatically route each method invocation to the CqlHandler instance bound to the current HTTP/CDI request.
• If CqlHandler is @ApplicationScoped, it routes to the single application-wide instance (which is thread-safe if stateless).
• The only caveat: If CqlHandler is @Dependent, injecting it into @ApplicationScoped CqlParser ties that single CqlHandler instance's lifecycle to CqlParser (making it effectively singleton-lived). If you actually want a fresh @Dependent instance per CqlQuery, inject Instance<CqlHandler> into CqlParser and call handlerInstance.get() inside parse().

Should CqlQuery Be a CDI Bean or a Plain Value Object?

Keep CqlQuery as a plain Java object (POJO / record), not a CDI bean.
• Queries carry per-request parsed state (like the CqlNode AST), making them classic value objects / domain data.
• Making value objects CDI beans adds proxy/lifecycle overhead and muddies separation between data (CqlQuery) and services (CqlParser, CqlHandler).
• Unnesting CqlQuery into its own top-level file/record is still good practice for readability and reuse by consumers, even if it stays a plain POJO rather than a bean.

Clean Pattern: Parser Injects Handler Proxy into CqlQuery

java
@ApplicationScoped
public class CqlParser implements QueryParser<CqlNode> {

    private final QueryHandler<CqlQuery> handler;

    @Inject
    public CqlParser(@Cql QueryHandler<CqlQuery> handler) {
        this.handler = handler; // Safe: CDI client proxy resolves scope per invocation
    }

    @Override
    public CqlQuery parse(String rawQuery) {
        CqlNode ast = parseToAst(rawQuery);
        return new CqlQuery(ast, handler);
    }
}
Verwende Code mit Vorsicht.
And CqlQuery (unnested as a clean record or class) encapsulates execution without exposing Query<?> wildcards to callers:
java
public record CqlQuery(CqlNode root, QueryHandler<CqlQuery> handler) implements Query<CqlNode> {

    @Override
    public QueryResult execute() {
        return handler.handle(this);
    }
}
Verwende Code mit Vorsicht.
(Note: If CqlQuery is ever serialized or cached across requests, mark handler as transient or keep execution on a QueryPipeline service so data stays separate from behavior.)
If you tell me what scope your QueryHandler uses (e.g., @RequestScoped, @ApplicationScoped, or @Dependent) and whether Query objects need to be serialized or cached, I can confirm if any lifecycle edge cases apply.


The Aggregating FCS Endpoint is a Clarin Federated Content Search (FCS) endpoint implementation.