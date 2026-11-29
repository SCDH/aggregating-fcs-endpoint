package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import eu.clarin.sru.server.fcs.Constants;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.UriInfo;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;

/**
 * The {@link FcsHelper} helps to evaluate <code>x-fcs-...</code> parameters and other stuff.
 */
@ApplicationScoped
public class FcsHelper {

	private static final Logger LOG = Logger.getLogger(FcsHelper.class);

	final UriInfo uriInfo;
	final Explain explainOperation;

	@Inject
	public FcsHelper(UriInfo uriInfo, Explain explainOperation) {
		this.uriInfo = uriInfo;
		this.explainOperation = explainOperation;
	}

	/**
	 * Whether the <code>x-fcs-context</code> parameter is set.
	 */
	public boolean hasFcsContext() {
		if (!uriInfo.getQueryParameters().containsKey(Constants.X_FCS_CONTEXT_KEY)) return false;
		// if (uriInfo.getQueryParameters().get(Constants.X_FCS_CONTEXT_KEY).size() == 0) return false;
		return !uriInfo.getQueryParameters().get(Constants.X_FCS_CONTEXT_KEY).isEmpty();
	}

	/**
	 * Returns the resource PIDs given on the <code>x-fcs-context</code> parameter.
	 */
	public List<String> getFcsContext() {
		// TODO: get from POST
		if (!uriInfo.getQueryParameters().containsKey(Constants.X_FCS_CONTEXT_KEY)) {
			return List.of();
		}
		Set<String> context = new HashSet<>();
		for (String parameters : uriInfo.getQueryParameters().get(Constants.X_FCS_CONTEXT_KEY)) {
			context.addAll(
					Arrays.stream(parameters.split(",")).map(String::strip).toList());
		}
		return List.copyOf(context.stream().toList());
	}

	/**
	 * Calls the {@link ResourceBackendMapping} cached by {@link Explain#getBackendMap()} and uses it to determine
	 * the backends required for the FCS context by the <code>x-fcs-context</code> parameter.
	 */
	public Uni<Set<String>> getBackendsRequiredForContext() {
		return explainOperation.getBackendMap().onItem().transform(resourceBackendMapping -> {
			Set<String> required = getFcsContext().stream()
					.map(pid -> resourceBackendMapping.backendByResource().get(pid))
					.collect(Collectors.toSet());
			LOG.debugf("required backends for x-fcs-context: %s", required);
			return required;
		});
	}
}
