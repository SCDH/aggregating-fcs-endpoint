package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.sru.adapter.DataView;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * The {@link DataViewLookup} encapsulates looking up data views for the explain record and possibly more in the future.
 */
@ApplicationScoped
public class DataViewLookup {

	final Instance<DataView<?, ?>> dataViews;

	final EndpointDescription.SupportedDataViews supportedDataViews;

	public DataViewLookup(Instance<DataView<?, ?>> dataViews) {
		this.dataViews = dataViews;
		// once create list of data views
		supportedDataViews = new EndpointDescription.SupportedDataViews();
		Set<String> seen = new HashSet<>();
		for (var dv : dataViews) {
			if (seen.contains(dv.uri())) continue;
			seen.add(dv.uri());
			EndpointDescription.SupportedDataViews.SupportedDataView dataView =
					new EndpointDescription.SupportedDataViews.SupportedDataView();
			dataView.setId(dv.identifier());
			dataView.setValue(dv.type());
			dataView.setDeliveryPolicy("send-by-default");
			supportedDataViews.getSupportedDataView().add(dataView);
		}
	}

	/**
	 * Returns a <code>ed:SupportedDataViews</code> object containing all the data views supported by at least one
	 * backend.
	 */
	public EndpointDescription.SupportedDataViews getSupportedDataViews() {
		return supportedDataViews;
	}

	/**
	 * Returns the {@link de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription.SupportedDataViews.SupportedDataView}
	 * JAXB object, that is requested by identifier. Having access to this serialized object is important for making IDREFs,
	 * which work by object reference in JAXB.
	 * @param identifier - the XML identifier of the supported data view.
	 * @return - the supported data view JAXB object, i.e., one of the objects contained in the return value of {@link #getSupportedDataViews()}.
	 */
	public Optional<EndpointDescription.SupportedDataViews.SupportedDataView> getSupportedDataView(String identifier) {
		for (EndpointDescription.SupportedDataViews.SupportedDataView dataView :
				supportedDataViews.getSupportedDataView()) {
			if (identifier.equals(dataView.getId())) {
				return Optional.of(dataView);
			}
		}
		return Optional.empty();
	}
}
