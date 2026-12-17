package com.puch.autopunchapp.core.base;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class FeatureRegistry {

    private static final List<AutoFeature> FEATURES = new ArrayList<>();

    public static void register(AutoFeature feature) {
        FEATURES.add(feature);
        Collections.sort(FEATURES, Comparator.comparingInt(AutoFeature::getNavOrder));
    }

    public static List<AutoFeature> getFeatures() {
        return new ArrayList<>(FEATURES);
    }

    public static AutoFeature findById(String featureId) {
        for (AutoFeature feature : FEATURES) {
            if (feature.getFeatureId().equals(featureId)) {
                return feature;
            }
        }
        return null;
    }
}
