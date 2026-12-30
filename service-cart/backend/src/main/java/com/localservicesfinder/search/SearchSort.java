package com.localservicesfinder.search;

public enum SearchSort {
    RECOMMENDED("recommended"),
    PRICE_LOW("price_low"),
    EXPERIENCE("experience"),
    NEWEST("newest");

    private final String parameter;

    SearchSort(String parameter) {
        this.parameter = parameter;
    }

    public String parameter() {
        return parameter;
    }

    public static SearchSort from(String value) {
        for (SearchSort sort : values()) {
            if (sort.parameter.equalsIgnoreCase(value)) return sort;
        }
        return RECOMMENDED;
    }
}
