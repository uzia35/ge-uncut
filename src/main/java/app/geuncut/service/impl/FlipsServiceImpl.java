package app.geuncut.service.impl;

import java.util.function.Consumer;
import java.util.Collections;
import javax.inject.Inject;
import javax.inject.Singleton;

import app.geuncut.api.ApiFailure;
import app.geuncut.api.GeUncutApi;
import app.geuncut.dto.FlipsResponse;
import app.geuncut.dto.ScanRequest;
import app.geuncut.service.FlipsService;

@Singleton
public class FlipsServiceImpl implements FlipsService {
	private final GeUncutApi api;

	@Inject
	public FlipsServiceImpl(GeUncutApi api) {
		this.api = api;
	}

	@Override
	public void fetch(ScanRequest request, Consumer<FlipsResponse> onSuccess, Consumer<ApiFailure> onError) {
		api.fetchFlips(request,
				response -> onSuccess.accept(normalize(response)),
				onError);
	}

	private static FlipsResponse normalize(FlipsResponse response) {
		if (response == null) {
			return FlipsResponse.builder().flips(Collections.emptyList()).build();
		}
		if (response.getFlips() == null) {
			return FlipsResponse.builder()
					.flips(Collections.emptyList())
					.myCapital(response.getMyCapital())
					.myMinProfit(response.getMyMinProfit())
					.myMinRoi(response.getMyMinRoi())
					.minProfitFloor(response.getMinProfitFloor())
					.minRoiFloor(response.getMinRoiFloor())
					.minProfitLowest(response.getMinProfitLowest())
					.minRoiLowest(response.getMinRoiLowest())
					.maxPositionCost(response.getMaxPositionCost())
					.flipsAtOnce(response.getFlipsAtOnce())
					.build();
		}
		return response;
	}
}
