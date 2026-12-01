package com.feedyourhunger.backend.support;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class TestRequests {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestRequests() {
    }

    public static RequestPostProcessor fromNewAddress() {
        int number = COUNTER.incrementAndGet();
        String address = "10.0." + (number / 250) + "." + (number % 250 + 1);
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }
}
