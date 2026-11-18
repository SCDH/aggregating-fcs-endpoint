package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.sru.model.response.DiagnosticsDefinition;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.ext.WriterInterceptor;
import jakarta.ws.rs.ext.WriterInterceptorContext;
import jakarta.xml.bind.JAXBElement;
import java.io.IOException;

/**
 * This a JAX-RS {@link WriterInterceptor} that adds the SRU diagnostics collected in the current request
 * to the response object right before serializing to XML.
 */
@RequestScoped
@Provider
public class SRUDiagnosticWriterInterceptor implements WriterInterceptor {

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Override
	public void aroundWriteTo(WriterInterceptorContext context) throws IOException, WebApplicationException {
		if (diagnosticContext.hasDiagnostics() && context.getEntity() instanceof JAXBElement<?> jaxbElement) {
			injectDiagnostics(jaxbElement.getValue());
		}
		context.proceed();
	}

	private void injectDiagnostics(Object responsePayload) {
		// response payloads may different containers for the diagnostics, so pattern matching is required
		switch (responsePayload) {
			case ExplainResponseDefinition resp -> {
				DiagnosticsDefinition diags = new DiagnosticsDefinition();
				diags.getDiagnostic().addAll(diagnosticContext.getDiagnostics());
				resp.setDiagnostics(diags);
			}
			case SearchRetrieveResponseDefinition resp -> {
				DiagnosticsDefinition diags = new DiagnosticsDefinition();
				diags.getDiagnostic().addAll(diagnosticContext.getDiagnostics());
				resp.setDiagnostics(diags);
			}
			default -> {
				// ignore
			}
		}
	}
}
