# Contrat SOAP Partner Store

Le XSD officiel de l'operation `CheckAvailability` est `partner-store.xsd`.

Le WSDL est publie automatiquement par Spring-WS apres le demarrage du service :
`http://localhost:8086/ws/partnerStore.wsdl`

Depuis un autre conteneur Docker :
`http://partner-store-service:8086/ws/partnerStore.wsdl`

Le WSDL est genere a partir du XSD par la configuration `WebServiceConfig`.
Il n'est donc pas necessaire de maintenir une deuxieme copie WSDL dans ce dossier.
