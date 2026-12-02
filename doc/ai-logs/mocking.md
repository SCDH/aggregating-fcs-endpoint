# Mocking Solr

### P

Wie kann ich mit Mockito eine Instanz von Apache Solr mocken?

### A

Um eine Instanz von Apache Solr (in der Regel SolrClient) mit Mockito zu mocken, erstellst du einen Mock des Clients und definierst das gewünschte Rückgabeverhalten für Methoden wie query() oder add().
Da Solr in verschiedenen Versionen (SolrJ 8 vs. SolrJ 9) leicht unterschiedliche Paketnamen nutzt (org.apache.solr.client.solrj.SolrClient), bleibt das Prinzip identisch.

1. Suchanfragen (query) mocken

Der häufigste Anwendungsfall ist das Mocken einer Suchanfrage inklusive der zurückgegebenen Dokumente (SolrDocumentList).

```Java
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeinSolrServiceTest {

    @Mock
    private SolrClient solrClient;

    @Mock
    private QueryResponse queryResponse;

    @InjectMocks
    private MeinSolrService meinService; // Deine Klasse, die SolrClient nutzt

    @Test
    void testSuche() throws Exception {
        // 1. Test-Dokumente vorbereiten
        SolrDocument doc = new SolrDocument();
        doc.addField("id", "123");
        doc.addField("title", "Test-Dokument");

        SolrDocumentList documentList = new SolrDocumentList();
        documentList.add(doc);
        documentList.setNumFound(1);

        // 2. Verhalten der Mocks definieren
        when(queryResponse.getResults()).thenReturn(documentList);
        // Falls du mit Collections arbeitest, nutze: solrClient.query(eq("meine_collection"), any(SolrQuery.class))
        when(solrClient.query(any(SolrQuery.class))).thenReturn(queryResponse);

        // 3. Methode ausführen & prüfen
        var ergebnis = meinService.sucheNachTitel("Test");
        
        assertEquals(1, ergebnis.size());
        assertEquals("123", ergebnis.get(0).getFieldValue("id"));
    }
}
```

Verwende Code mit Vorsicht.

2. Indexieren / Schreiben (add & commit) mocken

Wenn dein Code Daten in Solr speichert, musst du oft eine UpdateResponse zurückgeben und überprüfen, ob add() sowie commit() aufgerufen wurden.
```java
import org.apache.solr.client.solrj.response.UpdateResponse;
import org.apache.solr.common.SolrInputDocument;
import static org.mockito.Mockito.*;

@Test
void testDokumentSpeichern() throws Exception {
    UpdateResponse mockUpdateResponse = mock(UpdateResponse.class);
    when(mockUpdateResponse.getStatus()).thenReturn(0); // 0 = Erfolg in Solr

    when(solrClient.add(any(SolrInputDocument.class))).thenReturn(mockUpdateResponse);
    when(solrClient.commit()).thenReturn(mockUpdateResponse);

    // Methode ausführen
    meinService.speichereDokument("123", "Neuer Inhalt");

    // Verifizieren, dass Solr aufgerufen wurde
    verify(solrClient, times(1)).add(any(SolrInputDocument.class));
    verify(solrClient, times(1)).commit();
}
```
Verwende Code mit Vorsicht.

Wichtige Tipps für die Praxis

• SolrClient statt konkreter Implementierungen mocken: Mocke immer die abstrakte Basisklasse SolrClient und nicht konkrete Klassen wie Http2SolrClient oder CloudSolrClient. Das verhindert Probleme mit finalen Methoden oder internen HTTP-Verbindungen.
• Exceptions simulieren: Um Fehlerbehandlung zu testen, kannst du einfach eine SolrServerException werfen lassen:java
when(solrClient.query(any())).thenThrow(new SolrServerException("Solr nicht erreichbar"));
Verwende Code mit Vorsicht.
• Alternative für Integrationstests: Wenn du komplexe Solr-Queries (z. B. Facetten, Highlighting oder spezielle Filter-Syntax) wirklich testen willst, reicht Mockito nicht aus. Nutze dafür besser Testcontainers (mit dem offiziellen solr Docker-Image) oder den EmbeddedSolrServer.
Falls du deinen Code noch gezielter testen möchtest, teil mir gerne mit:
• Welche SolrJ-Version (z. B. 8 oder 9) du nutzt
• Ob du spezielle Features wie Beans (@Field), Facetten oder Exceptions mocken willst
Dann passe ich das Beispiel direkt für dich an.
KI-Antworten können Fehler enthalten. Weitere Informationen
        

### P
Ok. Es geht um 1, also um queries. Getestet wird eine Bean, die von einem Producer einen `HttpSolrClient` injeziert bekommt. Beim Testen, das ja ohne Bean-Manager gemacht wird, ersetze ich also einfach den injezierten HttpSolrClient durch den Mock?

### A

Ja, genau so funktioniert es. Da im reinen Unit-Test kein CDI-Container (wie Weld oder Quarkus Arc) läuft, wird der Producer ignoriert und Mockito injiziert stattdessen deinen Mock direkt in das Feld der Bean.

Umsetzung mit @InjectMocks

Wenn dein Feld in der Bean mit @Inject annotiert ist, erledigt @InjectMocks das Ersetzen automatisch per Reflection – selbst wenn das Feld private ist und keinen Setter hat.
Deine Bean (Produktivcode):

```Java
@ApplicationScoped
public class MeineSuchBean {

    @Inject
    private HttpSolrClient solrClient; // Wird im Betrieb vom Producer geliefert

    public List<String> suche(String suchbegriff) throws Exception {
        SolrQuery query = new SolrQuery(suchbegriff);
        QueryResponse response = solrClient.query(query);
        // ... Verarbeitung der Ergebnisse
    }
}
```
Verwende Code mit Vorsicht.
Dein Unit-Test:
```java
@ExtendWith(MockitoExtension.class)
class MeineSuchBeanTest {

    @Mock
    private HttpSolrClient solrClient; // Ersetzt den Producer-Client im Test

    @Mock
    private QueryResponse queryResponse;

    @InjectMocks
    private MeineSuchBean meineSuchBean; // Mockito schiebt den Mock hier hinein

    @Test
    void testSuche() throws Exception {
        // Setup
        SolrDocumentList docs = new SolrDocumentList();
        // ... docs befüllen
        when(queryResponse.getResults()).thenReturn(docs);
        when(solrClient.query(any(SolrQuery.class))).thenReturn(queryResponse);

        // Testaufruf
		meineSuchBean.suche("test");

        // Assertions...
    }
}
```


Drei Stolperfallen, auf die du achten solltest

1. Konkreter Typ beim Mock: Da deine Bean explizit HttpSolrClient (und nicht die Basisklasse SolrClient) erwartet, muss dein @Mock im Test ebenfalls vom Typ HttpSolrClient sein. Sonst findet @InjectMocks das Feld nicht und lässt es null.
2. Qualifiers (@Named, eigene Annotationen): Wenn dein @Inject einen CDI-Qualifier nutzt (z. B. @Inject @MeinSolrCore private HttpSolrClient solrClient), stört das Mockito nicht. Mockito ignoriert CDI-Annotationen und matched nur nach Typ und Feldname.
3. Konstruktor-Injektion: Falls du statt Field-Injection einen Konstruktor mit @Inject nutzt, funktioniert @InjectMocks genauso reibungslos. Falls die Bean mehrere Konstruktoren hat, wählt Mockito den Konstruktor mit den meisten Parametern.
Falls beim Ausführen des Tests eine NullPointerException oder ein Mockito-Fehler auftritt, teile gerne:
• Die Deklaration des Feldes/Konstruktors in deiner Bean
• Deine Java- und Mockito-Version (wegen möglicher Module-Restriktionen bei Reflection)
Dann schauen wir uns das Problem direkt an.

### P

Ok, danke, das verstehe ich jetzt. Nun sind die realen Verhältnisse aber noch etwas komplizierter: Die Bean, die ich testen möchte, bekommt nicht nur 1 `HttpSolrClient` injeziert, sondern eine ganze Client-Registry:

[...]


-- Schreibe ich jetzt am besten einen Mock für die gesamte Registry, wobei es dann z.B. um #getTarget(String) geht? Und dann muss ich ja noch den HttpSolrClient mocken, der in diesem Record `ResourceTarget` steckt! Also eine Schachtelung von Mocks. Oder? Wie schreibe ich das auf?


### A

Ja, genau so gehst du vor. Da SolrClientRegistry im Konstruktor echte HttpSolrClient-Instanzen über den Builder baut, ist es die sauberste Lösung, die gesamte SolrClientRegistry zu mocken.
Das gute Design deiner Registry kommt dir hier sehr entgegen: ResourceTarget ist ein Java record. Records sind einfache Datenbehälter, die du nicht mocken musst, sondern direkt mit new ResourceTarget(...) instanziierst und dabei deinen gemockten HttpSolrClient hineinsteckst.

So schreibst du das Setup auf


Du verbindest die Mocks in deinem Test wie eine kleine Kette:
Registry-Mock → liefert echtes ResourceTarget → enthält HttpSolrClient-Mock → liefert QueryResponse-Mock.

```java
import de.ulbms.scdh.search.sru.adapter.solr.SolrClientRegistry.ResourceTarget;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocumentList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeineZuTestendeBeanTest {

    @Mock
    private SolrClientRegistry registry;

    @Mock
    private HttpSolrClient solrClient;

    @Mock
    private QueryResponse queryResponse;

    // Nur mocken, wenn deine Bean auf Felder von config zugreift (z.B. target.config().name())
    @Mock
    private SolrConfigMapping.Collection collectionConfig;

    @InjectMocks
    private DeineZuTestendeBean zuTestendeBean;

    @Test
    void testSucheMitResourceId() throws Exception {
        // 1. Echtes Record mit den Mocks zusammenbauen
        ResourceTarget target = new ResourceTarget(solrClient, collectionConfig);

        // 2. Registry-Verhalten definieren
        when(registry.getTarget("meine-resource-id")).thenReturn(target);

        // 3. Solr-Client-Verhalten definieren
        SolrDocumentList docs = new SolrDocumentList();
        // ... docs mit Testdaten füllen
        when(queryResponse.getResults()).thenReturn(docs);
        
        // Falls deine Bean den Collection-Namen aus der Config übergibt:
        // when(collectionConfig.name()).thenReturn("my_core");
        // when(solrClient.query(eq("my_core"), any(SolrQuery.class))).thenReturn(queryResponse);
        
        // Oder ohne Collection-Namen:
        when(solrClient.query(any(SolrQuery.class))).thenReturn(queryResponse);

        // 4. Deine Bean aufrufen & Ergebnis prüfen
        var result = zuTestendeBean.deineSuchMethode("meine-resource-id", "suchbegriff");
        
        // Assertions...
    }
}
```

Verwende Code mit Vorsicht.

Warum das so gut funktioniert

• Kein RETURNS_DEEP_STUBS nötig: Mockito bietet zwar @Mock(answer = Answers.RETURNS_DEEP_STUBS), um verkettete Aufrufe (registry.getTarget(...).client().query(...)) automatisch zu mocken. Davon wird in der Praxis aber oft abgeraten, weil Tests dadurch schnell unübersichtlich werden. Das explizite Zusammenstecken über new ResourceTarget(solrClient, collectionConfig) ist viel lesbarer und typsicher.
• Konstruktor wird umgangen: Durch @Mock private SolrClientRegistry registry; ruft Mockito den Konstruktor der Registry gar nicht erst auf – du musst also keine aufwendige SolrConfigMapping-Struktur für den Test aufbauen.
• Mehrere Targets testen: Falls deine Bean Methoden wie getAllTargets() oder getEndpointDescriptionSources() nutzt, kannst du einfach ein zweites ResourceTarget mit einem zweiten @Mock HttpSolrClient client2 anlegen und when(registry.getAllTargets()).thenReturn(List.of(target1, target2)); definieren.
Falls deine Bean auf spezifische Properties aus SolrConfigMapping.Collection zugreift (z. B. Collection-Name oder Feld-Mappings) und du dir unsicher bist, wie du diese am besten im Test bereitstellst, zeig gerne kurz das Interface SolrConfigMapping oder den Aufruf in deiner Bean.

### P

Ja, es gibt Zugriffe auf die config, nämlich z.B. auf  `SolrConfigMapping.Collection.hitsField().q()`. Wie bekomme ich da Werte hinein? Geht das einfacher, als die gesamten Interfaces mit Test-Klassen zu impelementieren? Hier ist das Interface für die einigermaßen umfangreiche Solr-config:

### A

Ja, das geht viel einfacher, ohne eigene Test-Implementierungen der Interfaces schreiben zu müssen. Du hast zwei elegante Wege:
1. SmallRye Config im Test nutzen (Empfohlen): Da dein Interface @ConfigMapping nutzt, kannst du es mit drei Zeilen Code als echtes Objekt inklusive aller @WithDefault-Werte instanziieren.
2. Mockito.RETURNS_DEEP_STUBS: Wenn du nur 1–2 Werte überschreiben willst und keine Defaults brauchst.

Option 1: Echte Config mit SmallRye Config bauen (Empfohlen)

Da du Quarkus nutzt, ist smallrye-config bereits in deinem Klassenpfad. Damit bekommst du eine echte Instanz von SolrConfigMapping.Collection, bei der alle @WithDefault-Werte (wie "fcs-dataview-hits", "fcs", "id", etc.) automatisch befüllt sind.
java
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import io.smallrye.config.PropertiesConfigSource;
import java.util.Map;

// Hilfsmethode in deinem Test:
private SolrConfigMapping.Collection createTestCollectionConfig(Map<String, String> overrides) {
    SmallRyeConfig config = new SmallRyeConfigBuilder()
            .withMapping(SolrConfigMapping.Collection.class, "test.collection")
            // Optional: Einzelne Werte überschreiben (falls leer, greifen alle @WithDefault-Werte!)
            .withSources(new PropertiesConfigSource(overrides, "test-source"))
            .build();

    return config.getConfigMapping(SolrConfigMapping.Collection.class, "test.collection");
}
Verwende Code mit Vorsicht.
Anwendung im Test:
java
@Test
void testSuche() throws Exception {
    // 1. Echte Collection-Config erzeugen (alle @WithDefault-Werte sind sofort aktiv!)
    // Optional kannst du hier gezielt Werte überschreiben:
    var collectionConfig = createTestCollectionConfig(Map.of(
        "test.collection.name", "mein-core",
        "test.collection.hits-field.q", "custom-hits-field"
    ));

    // 2. Ins Record stecken
    ResourceTarget target = new ResourceTarget(solrClient, collectionConfig);
    when(registry.getTarget("res-1")).thenReturn(target);

    // ... restlicher Test
}
Verwende Code mit Vorsicht.
Vorteil: Deine @WithDefault-Annotationen werden direkt mitgetestet und du bekommst keine NullPointerException, wenn deine Bean auf verschachtelte Felder wie collection.hitsFields().pidField() zugreift.

Option 2: RETURNS_DEEP_STUBS mit Mockito

Wenn du SmallRye Config nicht im Unit-Test initialisieren möchtest und nur ganz wenige Methoden aufrufst, kannst du beim @Mock für Collection die Option answer = Answers.RETURNS_DEEP_STUBS aktivieren. Damit erlaubt Mockito verkettetes Stubbing wie when(a.b().c()).thenReturn(...).
java
import org.mockito.Answers;

@ExtendWith(MockitoExtension.class)
class DeineZuTestendeBeanTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private SolrConfigMapping.Collection collectionConfig;

    @Test
    void testSuche() throws Exception {
        // Verkettetes Stubbing funktioniert jetzt direkt:
        when(collectionConfig.name()).thenReturn("fcs");
        when(collectionConfig.hitsField().q()).thenReturn("fcs-dataview-hits");
        when(collectionConfig.hitsFields().pidField()).thenReturn("id");

        ResourceTarget target = new ResourceTarget(solrClient, collectionConfig);
        // ...
    }
}
Verwende Code mit Vorsicht.
Nachteil: Jedes Feld, das deine Bean aufruft, aber du im Test nicht explizit mit when(...) definiert hast, liefert null (oder 0/false) zurück – die @WithDefault-Annotationen werden hier ignoriert.
Falls beim Einsatz von SmallRye Config im Unit-Test noch ein Mapping-Fehler auftritt (z. B. wegen nicht-optionaler Set<String>-Felder wie resources() ohne @WithDefault), sag kurz Bescheid – dann ergänzen wir die passenden Default-Properties für den SmallRyeConfigBuilder.


### P

That's working fine. Next hurdle: The tested bean gets another bean injects that again get config injected (but different interface), but that bean comes from an other package. So, from the testing package, I can't provide that beans property, unless I would make it public, which I don't want. Is there an elegant way to solve this? Or would you recommend using `@QuarkusTest` to bring up the bean manager and then perhaps use `src/test/resources/application.properties` as config source?

### A

I would avoid jumping to @QuarkusTest just for this and instead mock that secondary bean in your current unit test, or use constructor injection in your bean under test.
Pulling in @QuarkusTest boots the entire Quarkus CDI container, HTTP server, and config subsystem, which turns a fast millisecond unit test into a multi-second integration test. You only need @QuarkusTest if you specifically want to test the integration of multiple real beans together.
Here are the three cleanest ways to solve the cross-package visibility issue without making fields public:

1. Mock the secondary bean (Recommended for pure unit tests)

If your bean under test delegates work to this second bean, you shouldn't be instantiating the second bean with real config in a unit test anyway—just mock it. @InjectMocks injects mocks into private or package-private fields across any package boundary via reflection.
java
@ExtendWith(MockitoExtension.class)
class YourBeanTest {

    @Mock
    private SolrClientRegistry registry;

    @Mock
    private OtherPackageBean otherBean; // Mocked directly—no config needed!

    @InjectMocks
    private YourBean yourBean; // Mockito injects both mocks regardless of package

    @Test
    void testLogic() {
        when(otherBean.someMethod(any())).thenReturn("expected-value");
        // ...
    }
}
Verwende Code mit Vorsicht.

2. Switch to Constructor Injection (Best architectural practice)

In Quarkus (and modern Java), constructor injection is strongly preferred over field injection (@Inject on fields). If your bean takes its dependencies via a public (or package-private) constructor, you don't even need @InjectMocks or reflection—you just call new YourBean(...) in your test, even across packages.
java
// In your production bean:
@ApplicationScoped
public class YourBean {

    private final SolrClientRegistry registry;
    private final OtherPackageBean otherBean;

    // @Inject is optional in Quarkus when there is only one constructor
    public YourBean(SolrClientRegistry registry, OtherPackageBean otherBean) {
        this.registry = registry;
        this.otherBean = otherBean;
    }
}
Verwende Code mit Vorsicht.
Now, in your test (from any package), you can instantiate OtherPackageBean with its own SmallRyeConfig mapping (if it has a public constructor) or pass a mock directly into new YourBean(registry, otherBean).

3. When @QuarkusTest + @InjectMock actually makes sense

If OtherPackageBean contains complex logic that you must test alongside YourBean (making this an integration test rather than a unit test), then @QuarkusTest is the right tool. Quarkus provides @InjectMock (from io.quarkus.test.junit.mockito.InjectMock) so you can let Quarkus wire up OtherPackageBean from src/test/resources/application.properties while still mocking SolrClientRegistry so you don't hit a real Solr server:
java
@QuarkusTest
class YourBeanIntegrationTest {

    @InjectMock
    SolrClientRegistry registry; // Replaces the real bean in the Quarkus CDI container

    @Inject
    YourBean yourBean; // Real bean, wired with real OtherPackageBean + test application.properties

    @Test
    void testIntegration() {
        // Stub registry.getTarget(...) just like before
    }
}
Verwende Code mit Vorsicht.
(Note: @InjectMock requires the quarkus-junit5-mockito dependency.)
If you'd like to keep this as a fast unit test, let me know:
• Whether OtherPackageBean is something you want to mock or run with real logic
• How OtherPackageBean currently receives its dependencies (field vs. constructor injection)
I can show you the exact setup for that case.


### P (constructor injection)


So, is "Prefer constructor injection over field injection!" a general rule? It's a little more to write, but the benefit for testing and encapsulation is definitively worth it.


### A

Yes, "prefer constructor injection over field injection" is a widely accepted best practice across the entire modern Java ecosystem—including Quarkus, Spring, Jakarta EE, and Micronaut.
While it requires a few extra lines of boilerplate, the architectural and testing benefits make it worth the trade-off:

Why Constructor Injection Wins

• Frictionless Unit Testing: You can instantiate your class with new MyBean(mockA, mockB) in plain Java without needing @InjectMocks, reflection, or a running DI container.
• Immutability & Thread Safety: Dependencies can be marked private final, guaranteeing they are initialized once when the object is created and never accidentally reassigned later.
• Explicit Dependencies: A constructor acts as a clear contract. If a class suddenly needs 8 constructor parameters, it immediately signals a code smell (violating the Single Responsibility Principle) that field injection tends to hide.
• Prevention of NullPointerException: It is impossible to instantiate the class outside a container in a half-baked state with missing null dependencies—the compiler forces you to pass everything required.
• Early Detection of Circular Dependencies: If Bean A requires Bean B and Bean B requires Bean A, constructor injection fails fast at startup rather than causing subtle runtime issues.

Two Tips to Reduce the Boilerplate in Quarkus

1. Omit @Inject: In Quarkus (ArC), if a bean has only one constructor, you don't even need to annotate it with @Inject. Quarkus automatically uses it for dependency injection.
2. Use Lombok (@RequiredArgsConstructor): If you use Lombok in your project, annotating your class with @RequiredArgsConstructor generates the constructor for all final fields automatically, giving you the clean look of field injection with all the benefits of constructor injection.

The Only Exception

The rare case where field or setter injection is still needed is when resolving an unavoidable circular dependency (often a sign to refactor) or when subclassing a framework class where overriding the constructor is awkward.
If you're refactoring your beans toward constructor injection, let me know if you'd like tips on handling Quarkus proxy requirements (such as needing a package-private no-args constructor for @ApplicationScoped beans in certain edge cases).


### P

I get a `No completion (or failure) event received in the last 10000 ms`. What goes wrong?

### A

That error (No completion (or failure) event received in the last 10000 ms) comes from a reactive framework—almost certainly Mutiny (Uni.await().atMost(Duration.ofSeconds(10))), which Quarkus uses under the hood.
It means your code is waiting on a reactive pipeline or CompletableFuture that never finishes. In a unit test with mocks, this happens for one of three very common reasons:

1. Argument Mismatch on requestAsync(...) (Most Likely)

When a Mockito stub doesn't match the exact arguments passed at runtime, Mockito returns its default value: null.
• If solrClient.requestAsync(...) returns null, and your code passes that null into Uni.createFrom().completionStage(...) or chains .thenApply(...) on it, the pipeline either hangs silently or fails in a background thread that your await() never hears about.
• Check: Are you using eq("collection-name") in when(...), while at runtime collection is null or a different string?
Fix: Temporarily use wide any() matchers for both arguments to see if it unblocks the test:
java
when(solrClient.requestAsync(any(), any()))
        .thenReturn(CompletableFuture.completedFuture(responsePayload));
Verwende Code mit Vorsicht.
(Note: In Mockito, any() matches null as well, whereas any(String.class) does not match null!)

2. An Unstubbed Method Returning null Inside an Async Block

If you are running code inside managedExecutor.supplyAsync(...) or Uni.createFrom().item(...) and a NullPointerException happens inside it (for example, because a config value or mock method wasn't stubbed), that exception might be swallowed if the future isn't properly wired to the outer Uni/CompletableFuture you are awaiting.
Fix: Add a quick System.out.println or breakpoint right before and after solrClient.requestAsync(...) in your production bean to see which line it reaches before stalling.

3. Thread Deadlock with ManagedExecutor

If your bean submits a task to ManagedExecutor, and inside that task it submits another task to the same ManagedExecutor and blocks (.get() / .join() / .await()), a small thread pool (e.g., maxAsync(1) or maxAsync(2)) can deadlock because all worker threads are busy waiting for tasks queued behind them.
Fix: Either increase maxAsync(10) in your test setup, or mock ManagedExecutor to run tasks synchronously on the calling thread.
If loosening the Mockito matchers to any(), any() doesn't immediately fix the timeout, share the method in your bean that calls requestAsync (about 10–15 lines) and I can spot where the reactive pipeline is stalling.
KI-Antworten können Fehler enthalten. Weitere Informationen

### P

Ok, by adding logging to my Mutiny-Pipeline, I can conform, that the mock works, since I see an immediate response to the request. And even after `.emitOn(managedExecutor)` the next step is immediately there. So, I'll investigate on the pipeline and find the component, that blocks.

### A

That's a great diagnostic step—confirming that both the requestAsync mock and .emitOn(managedExecutor) fire immediately rules out the Solr client and the executor completely.
Since the pipeline stalls after .emitOn(managedExecutor), look closely at the steps right after it:
• Unstubbed mock calls: If a downstream step calls a method on otherBean or collectionConfig that returns null (or returns an empty/uncompleted Uni or CompletionStage), Mutiny can stall if a stage expects a reactive type back (like flatMap / chain receiving null).
• Uncaught exceptions inside async callbacks: Adding .onFailure().invoke(Throwable::printStackTrace) right before .await() will immediately reveal if a NullPointerException or JAXBException is occurring inside one of the downstream stages.
• Multi without completion: If your pipeline converts to a Multi (e.g., via Multi.createFrom().emitter(...)), make sure emitter.complete() is actually reached.
If you track down the blocking operator or get a stack trace and want a second pair of eyes on that part of the pipeline, feel free to share it here.

### P

I think, it's simply a matter of writing the test code for a Mutiny-Pipeline. Here is the bean under test with `.onItem().invoke(... LOG.debugf(...))` for logging: 

```Java```Java
package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import de.ulbms.scdh.search.sru.query.Query;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import java.util.List;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.jboss.logging.Logger;

/**
 * The {@link SolrSearchRetrieveAdapter} is the workhorse for 1. translating and 2. distributing an FCS searchRetrieve
 * request to the configured Solr instances and collections, then 3. receiving their responses and translating them
 * to a dataview (representation), and finally 4. sending the resulting {@link SearchBatch}s back to the calling
 * {@link de.ulbms.scdh.search.sru.operations.SearchRetrieve} operation bean.<p/>
 *
 * For concrete operations this bean needs a {@link QueryBuilder} for translating the SRU request into the backend
 * language and a {@link DataView} for translating the backends response to an SRU response. The bean manager injects
 * these dependencies.
 */
// @ApplicationScoped
public class SolrSearchRetrieveAdapter implements SearchRetrieveAdapter {

	private static final Logger LOG = Logger.getLogger(SolrSearchRetrieveAdapter.class);

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	@Inject
	SolrClientRegistry clients;

	@Inject
	@All
	protected List<DataView<QueryResponse, SolrConfigMapping.Collection>> dataViews;

	@Inject
	@All
	List<QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection>> queryBuilders;

	/**
	 * A hook for managing which Solr targets will be requested.
	 */
	protected List<SolrClientRegistry.ResourceTarget> filterTargets() {
		return clients.getEndpointDescriptionSources();
	}

	@Override
	public final Multi<SearchBatch> searchRetrieve(Query<?> query) {
		// get dataview
		DataView<QueryResponse, SolrConfigMapping.Collection> dataView = getDataView();
		if (dataView == null) {
			// no data view -> no resulting search batch; diagnostics are added in getDataView()
			return Multi.createFrom().empty();
		}
		// get query builder
		QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder = getQueryBuilder(query);
		if (queryBuilder == null) {
			return Multi.createFrom().empty();
			// diags are added in getQueryBuilder
		}
		// file requests to all backends in parallel
		return Multi.createFrom()
				.iterable(filterTargets())
				// run all search requests in parallel, each in its own async Uni pipeline, which emits a Multi with
				// 1 item or zero items on failure. transformToMultiAndMerge merges them, i.e. flattens the item list.
				.onItem()
				.transformToMultiAndMerge(t -> executeSingle(
						query,
						(QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection>) queryBuilder,
						dataView,
						t));
	}

	private Multi<SearchBatch> executeSingle(
			Query<?> query,
			QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder,
			DataView<QueryResponse, SolrConfigMapping.Collection> dataView,
			SolrClientRegistry.ResourceTarget target) {

		// make query for the specific backend
		QueryRequest request = new QueryRequest(queryBuilder.build(query, target.config()));

		// fire request and transform result asynchronously
		return Uni.createFrom()
				.completionStage(() -> {
						LOG.debugf("requesting Solr");
						return target.client().requestAsync(request, target.config().name()); })
				// hand thread control back to Quarkus (Solr is managing its own)
				.emitOn(managedExecutor)
				.onItem()
				.invoke(() -> LOG.debugf("got response"))
				// read response and transform result
				.map(QueryResponse::new)
				.onItem()
				.invoke((r) -> {
					LOG.debugf("%s", r);
				})
				.map(r -> dataView.toXml(r, target.config()))
				.onItem()
				.invoke((searchBatch) -> {
					LOG.debugf("transformed to search batch %s of size %s", searchBatch, searchBatch.totalHits());
				})
				// to Multi for the sake of error handling: on error: zero items, no error: 1 item
				.toMulti()
				// diagnostics as side on failure
				.onFailure()
				.invoke(e -> {
					target.config().resources().forEach(resourceId -> {
						diagnosticContext.add(diagnosticMapper.map(resourceId, e));
					});
				})
				// stop propagating failures
				.onFailure()
				.recoverWithCompletion();
	}

	protected DataView<QueryResponse, SolrConfigMapping.Collection> getDataView() {
		if (!dataViews.isEmpty()) {
			return dataViews.getFirst();
		}
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diagnosticContext.add(diag);
		return null;
	}

	protected QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection> getQueryBuilder(Query<?> query) {
		for (QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder : queryBuilders) {
			if (query.getClass().isAssignableFrom(queryBuilder.fromClass())) {
				return (QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection>) queryBuilder;
			}
		}
		// not found! add diags TODO
		return null;
	}
}
``````
 
And here is the log:

```
2026-11-25 08:08:57,912 DEBUG [de.ulbms.scdh.search.fcs.adapter.solr.SolrBasicSearchAdapter] (main) solr query: q=fcs-dataview-hits:Fischmarkt&hl=true&hl.fl=fcs-dataview-hits&hl.simple.pre=<hits:Hit>&hl.simple.post=</hits:Hit>&hl.q=fcs-dataview-hits:Fischmarkt
2026-11-25 08:08:57,923 DEBUG [de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter] (main) requesting Solr
2026-11-25 08:08:57,924 DEBUG [de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter] (pool-3-thread-1) got response
2026-11-25 08:08:57,925 DEBUG [de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter] (pool-3-thread-1) {response={numFound=1,numFoundExact=true,start=0,docs=[SolrDocument{id=dio.project-1.article-13.setion-182.item-280, fcs-dataview-hits=Die hochrechteckige Platte wurde im Juni 2005 im Bereich <hits:Hit>Fischmarkt</hits:Hit>/Semlower Tor gefunden. Sie ist an der oberen Schmalseite geringfügig verkürzt, weshalb die ursprünglich dort angebrachte Schriftleiste fehlt. }]}}
2026-11-25 08:08:57,929 DEBUG [de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter] (pool-3-thread-1) transformed to search batch SearchBatch[sortKey=null, totalHits=1, records=[de.ulbms.scdh.search.sru.model.response.RecordDefinition@2af6a4a8]] of size 1
```

```And here is the snippet of test code:

```Java```
		// run Mutiny pipeline
		AssertSubscriber<SearchBatch> subscriber =
				adapter.searchRetrieve(query).subscribe().withSubscriber(AssertSubscriber.create());
		List<SearchBatch> batches = subscriber.awaitCompletion().getItems();
		assertEquals(0, diagnosticContext.getDiagnostics().size());
		assertEquals(1, batches.size());
```
```
Can you confirm my analysis? And if so: How should I change the code for testing the pipeline?

### A

Yes, your analysis is 100% spot on. Look at the last log line—your entire executeSingle pipeline succeeded and produced SearchBatch[sortKey=null, totalHits=1, ...], yet AssertSubscriber timed out waiting for completion.

Why It Hangs

AssertSubscriber.create() creates a subscriber with an initial demand of 0 (reactive streams backpressure).
• Your Multi emits its item on pool-3-thread-1 (because of .emitOn(managedExecutor)), and because AssertSubscriber hasn't requested any items yet (request(0)), Mutiny buffers the item and withholds the onCompletion signal until downstream signals demand!
• Meanwhile, awaitCompletion() blocks the main thread waiting for onCompletion—creating a classic backpressure deadlock.

The Fix: Request Items in AssertSubscriber

Pass Long.MAX_VALUE (or the expected number of items, e.g., 10) to AssertSubscriber.create(...) so it immediately requests items from the Multi:

```java
// Pass Long.MAX_VALUE to request unbounded demand!
AssertSubscriber<SearchBatch> subscriber = adapter.searchRetrieve(query)
        .subscribe()
        .withSubscriber(AssertSubscriber.create(Long.MAX_VALUE));

List<SearchBatch> batches = subscriber
        .awaitCompletion(Duration.ofSeconds(2))
        .getItems();

assertEquals(0, diagnosticContext.getDiagnostics().size());
assertEquals(1, batches.size());
```

Verwende Code mit Vorsicht.

Even Simpler Alternative (No AssertSubscriber Needed)

If you don't explicitly need to test backpressure behavior (like subscriber.request(1)), Mutiny's .collect().asList() is much cleaner and automatically requests Long.MAX_VALUE:
```java
List<SearchBatch> batches = adapter.searchRetrieve(query)
        .collect().asList()
        .await().atMost(Duration.ofSeconds(2));

assertEquals(0, diagnosticContext.getDiagnostics().size());
assertEquals(1, batches.size());
```

Verwende Code mit Vorsicht.
(Note: Notice in your logs that transformed to search batch ... of size 1 happened at 08:08:57,929—just 17 milliseconds after the test started! Everything in your adapter and mocks is working cleanly.)
If you also want to write a test case for the failure recovery path (where requestAsync fails and diagnosticContext gets populated while batches returns empty), let me know if you need any tips on setting up that assertion.

