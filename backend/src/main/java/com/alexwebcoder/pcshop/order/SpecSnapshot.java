package com.alexwebcoder.pcshop.order;

import com.alexwebcoder.pcshop.common.LocalizedText;

/** A product spec as it was when the order was placed, stored as JSON in the order line. */
record SpecSnapshot(String key, LocalizedText label, String value) {
}
