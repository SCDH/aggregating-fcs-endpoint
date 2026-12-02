# `x-fcs-context` und dyamische Resourcen-Verwaltung

Ich habe in Quarkus einen Webservice (Clarin Federated Content Search,
aka Clarin FCS, aka Text+ FCS) geschrieben. Der Service leitet
eingehende SRU-Requests an backends weiter und sammelt die Antworten
ein und fügt sie zu einer SRU-XML response zusammen. Es gibt
Backend-Adapter für Solr und SQL-Backends. Jede Art von Backend kann
wiederum mehrere Backend-Instanzen und darin wieder verschiedene
collections oder databases bedienen. Alles funktioniert in
Mutiny-Pipelines, non-blocking IO, async und parallel.

Die Clarin FCS Spezifikation baut auf SRU auf, erweitert dieses aber
und schränkt es auch ein, so z.B. wird von CQL nur ein Subset
verwendet. Und es gibt einen zusätzliche Parameter `x-fcs-context`,
mit dem ein Client die Such auf bestimmte Ressourcen per PID
einschränken kann. Hier die Spezifikation:
https://clarin-eric.github.io/fcs-misc/fcs-core-2-specs/fcs-core-2.html

Ich möchte mit dir Ansätze zur Verarbeitung des Parameters
`x-fcs-context` diskutieren.

Weil mein Endpunkt Suchen aus vielen Projekten, die an der Institution
beheimatet sind, aggregiert, wird die Endpoint-Description, die bei
der Operation `explain` ausgeliefert wird, aus den Backends
gewonnen. Statisch eine XML-Datei zu hinterlegen wäre zu aufwändig,
zumal es nicht nur die Top-Level-Ressourcen der angeschlossenen
Projekte gibt, sondern auch jede Menge darin verschachtelter
Ressourcen.

Das heißt allerdings auch: Es gibt ahead-of-time kein Mapping von
Resource-PIDs auf Backends. Bei einer Einschränkung der Suche auf
einzelne Ressourcen per `x-fcs-context`-Parameter ist also erst einmal
nicht klar, in welchem Backend gesucht werden muss.

Zur Lösung des Problems fallen mir 2 Ansätze ein:

1. Suche über alle Backends mit einem weiteren where-Klausel `... AND
pid in $fcs-context` (Pseudo-Code). Der Service setzt dann die
Antworten der Backends zusammen, und er erhält von Backends, die die
Resource nicht haben, immer leere Search-Batches. Weil die
`<sru:SearchRetrieveResponse>` nur ein Element die Gesamtzahl der Hits
aufführt, und leere SearchBatches nicht zur Response beitragen, wäre
die Response sauber. (Korrigiere mich, wenn nicht.)

Nachteil: Es werden immer alle Backends nachgefragt, und die Response
kann erst rausgehen, wenn auch das langsamste geantwortet hat.

2. Vorhalten eines Mapping von resourceIds zu Backends. 

Vorteil: Nur das relevante Backend wird angefragt (bzw. ggf. mehrere
wenn `x-fcs-context` eine Liste von PIDs angibt).

Nachteil: a) Caching und alle Probleme, die damit verbunden sind. b)
Der Service muss dann einen Zustand verwalten. c) Mir wäre die
technische Umsetzung unklar.

Was meinst du?
