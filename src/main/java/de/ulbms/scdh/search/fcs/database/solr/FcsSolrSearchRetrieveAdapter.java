package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.sru.adapter.solr.SolrClientRegistry;
import de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.UriInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * This is a slight extension of the {@link SolrSearchRetrieveAdapter}. It makes the Solr adapter capable of
 * evaluating the <code>x-fcs-context</code> parameter.
 */
@ApplicationScoped
public class FcsSolrSearchRetrieveAdapter extends SolrSearchRetrieveAdapter {

	public static final String X_FCS_CONTEXT_PARAM = "x-fcs-context";

	@Inject
	SolrClientRegistry clients;

	@Inject
	UriInfo uriInfo;

	/**
	 * This implements the <code>x-fcs-context</code> query parameter.
	 */
	@Override
	protected List<SolrClientRegistry.ResourceTarget> filterTargets() {
		if (!uriInfo.getQueryParameters().containsKey(X_FCS_CONTEXT_PARAM)) {
			// when parameter not present: run on all targets
			return clients.getEndpointDescriptionSources();
		}
		// filter all targets for the requested search context
		List<SolrClientRegistry.ResourceTarget> targets = new ArrayList<>();
		uriInfo.getQueryParameters()
				.get(X_FCS_CONTEXT_PARAM)
				.forEach(s -> Arrays.stream(s.split(",")).forEach(pid -> {
					SolrClientRegistry.ResourceTarget target = clients.getTarget(pid);
					if (target != null) {
						targets.add(target);
					}
				}));
		// add dynamic resources ?
		targets.addAll(clients.getEndpointDescriptionSources());
		return targets;
	}
}
