package de.ulbms.scdh.search.fcs.adapter.solr;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.adapter.solr.SolrClientRegistry;
import de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.UriInfo;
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

	@Inject
	FcsHelper fcsHelper;

	/**
	 * This implements the <code>x-fcs-context</code> query parameter.
	 */
	@Override
	protected Uni<List<SolrClientRegistry.ResourceTarget>> filterTargets() {
		if (!fcsHelper.hasFcsContext()) {
			// when parameter not present: run on all targets
			return super.filterTargets();
		}
		return Uni.combine()
				.all()
				.unis(fcsHelper.getBackendsRequiredForContext(), super.filterTargets())
				.asTuple()
				// tuple: (set of required backends, list of sql-backends)
				.map(tuple -> tuple.getItem2().stream()
						.filter(backend -> tuple.getItem1().contains(backend.name()))
						.toList());
	}
}
