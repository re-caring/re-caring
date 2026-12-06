package com.recaring.place.business;

import com.recaring.place.implement.KakaoPlaceSearchClient;
import com.recaring.place.vo.Place;
import com.recaring.place.vo.PlaceSearchCondition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class PlaceService {

    private static final int MIN_BIASED_RESULT_COUNT = 3;
    private static final int MAX_RESULT_COUNT = 5;

    private final KakaoPlaceSearchClient kakaoPlaceSearchClient;

    public List<Place> searchPlaces(PlaceSearchCondition condition) {
        List<Place> biasedPlaces = kakaoPlaceSearchClient.search(condition);

        if (!condition.hasBias() || isTrustworthy(biasedPlaces, condition)) {
            return biasedPlaces;
        }

        List<Place> nationwidePlaces = kakaoPlaceSearchClient.search(condition.withoutBias());
        return merge(nationwidePlaces, biasedPlaces);
    }

    private boolean isTrustworthy(List<Place> places, PlaceSearchCondition condition) {
        return places.size() >= MIN_BIASED_RESULT_COUNT && containsKeyword(places, condition);
    }

    private boolean containsKeyword(List<Place> places, PlaceSearchCondition condition) {
        return places.stream()
                .anyMatch(place -> condition.keyword().matches(place.name()));
    }

    private List<Place> merge(List<Place> primary, List<Place> secondary) {
        Map<String, Place> merged = new LinkedHashMap<>();
        Stream.concat(primary.stream(), secondary.stream())
                .forEach(place -> merged.putIfAbsent(place.placeId(), place));

        return merged.values().stream()
                .limit(MAX_RESULT_COUNT)
                .toList();
    }
}
