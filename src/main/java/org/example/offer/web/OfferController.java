package org.example.offer.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/v1")
public class OfferController {

    private final UserSegmentService userSegmentService;

    // store multiple offers per restaurant
    private final Map<Integer, List<Map<String, Object>>> offersByRestaurant = new ConcurrentHashMap<>();

    public OfferController(UserSegmentService userSegmentService) {
        this.userSegmentService = userSegmentService;
    }

    @PostMapping("/offer")
    public ResponseEntity<?> addOffer(@RequestBody Map<String, Object> offer) {
        // --- basic validation ---
        if (!offer.containsKey("restaurant_id") || !offer.containsKey("offer_type")
                || !offer.containsKey("offer_value") || !offer.containsKey("customer_segment")) {
            return ResponseEntity.badRequest().body(Map.of("error", "validation_error"));
        }
        int restaurantId = ((Number) offer.get("restaurant_id")).intValue();
        String offerType = String.valueOf(offer.get("offer_type")).toUpperCase(Locale.ROOT).trim();
        double value = ((Number) offer.get("offer_value")).doubleValue();
        List<?> segList = (List<?>) offer.get("customer_segment");
        if (value < 0) return ResponseEntity.badRequest().body(Map.of("error", "offer_value>=0"));
        if ((offerType.equals("FLATXPERCENT") || offerType.equals("FLATX%")) && (value < 0 || value > 100)) {
            return ResponseEntity.badRequest().body(Map.of("error", "percent_in_[0,100]"));
        }
        if (segList == null || segList.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "segments_required"));
        }

        offersByRestaurant.computeIfAbsent(restaurantId, k -> new ArrayList<>()).add(offer);
        return ResponseEntity.ok(Map.of("response_msg", "success"));
    }

    @PostMapping("/cart/apply_offer")
    public ResponseEntity<?> applyOffer(@RequestBody Map<String, Object> cart) {
        // --- validation ---
        if (!cart.containsKey("cart_value") || !cart.containsKey("user_id") || !cart.containsKey("restaurant_id")) {
            return ResponseEntity.badRequest().body(Map.of("error", "validation_error"));
        }
        double cartValRaw = ((Number) cart.get("cart_value")).doubleValue();
        if (cartValRaw < 0) return ResponseEntity.badRequest().body(Map.of("error", "cart_value>=0"));

        BigDecimal cartValue = BigDecimal.valueOf(cartValRaw);
        int userId = ((Number) cart.get("user_id")).intValue();
        int restaurantId = ((Number) cart.get("restaurant_id")).intValue();

        // fetch user segment (may throw UpstreamException -> handled globally as 503)
        String userSegment = userSegmentService.fetchSegmentForUserOrThrow(userId);
        if (userSegment == null) {
            // if upstream returned 200 with null/empty segment, treat as no discount
            return ResponseEntity.ok(Map.of("cart_value", scale2(cartValue).doubleValue()));
        }

        List<Map<String, Object>> offers = offersByRestaurant.getOrDefault(restaurantId, List.of());
        BigDecimal best = cartValue;

        for (Map<String, Object> offer : offers) {
            @SuppressWarnings("unchecked")
            List<String> segs = (List<String>) offer.get("customer_segment");
            if (segs == null || !segs.stream().map(s -> s.toLowerCase(Locale.ROOT))
                    .toList().contains(userSegment.toLowerCase(Locale.ROOT))) {
                continue;
            }
            String type = String.valueOf(offer.get("offer_type")).toUpperCase(Locale.ROOT).trim();
            double val = ((Number) offer.get("offer_value")).doubleValue();

            BigDecimal candidate = switch (type) {
                case "FLATX" -> floorZero(cartValue.subtract(BigDecimal.valueOf(val)));
                case "FLATXPERCENT", "FLATX%" -> {
                    BigDecimal disc = cartValue.multiply(BigDecimal.valueOf(val))
                            .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
                    yield floorZero(cartValue.subtract(disc));
                }
                default -> cartValue;
            };
            if (candidate.compareTo(best) < 0) best = candidate; // choose lowest payable
        }

        return ResponseEntity.ok(Map.of("cart_value", scale2(best).doubleValue()));
    }

    private static BigDecimal floorZero(BigDecimal x) {
        return x.max(BigDecimal.ZERO);
    }

    private static BigDecimal scale2(BigDecimal x) {
        return x.setScale(2, RoundingMode.HALF_UP);
    }
}
