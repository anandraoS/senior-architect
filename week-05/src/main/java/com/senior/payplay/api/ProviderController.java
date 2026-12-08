package com.senior.payplay.api;

import java.util.Comparator;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.ProviderView;

import tools.jackson.databind.json.JsonMapper;

/**
 * {@code GET /api/v1/providers}: the enabled providers, ascending by name. This is the Factory/registry made visible: the
 * list changes when {@code payplay.providers.enabled} changes, and no controller or core code changes with it.
 */
@RestController
@RequestMapping("/api/v1")
public class ProviderController {

    private final PaymentFacade facade;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param mapper the single web-layer mapper
     */
    public ProviderController(PaymentFacade facade, JsonMapper mapper) {
        this.facade = facade;
        this.mapper = mapper;
    }

    /** The enabled providers. */
    @GetMapping("/providers")
    public ResponseEntity<String> providers() {
        List<ProviderView> items = facade.providers().stream()
                .sorted(Comparator.comparing(ProviderView::name))
                .toList();
        return Responses.ok(mapper, new Responses.Items<>(items));
    }
}
