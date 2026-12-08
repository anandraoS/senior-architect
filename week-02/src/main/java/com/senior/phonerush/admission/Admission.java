package com.senior.phonerush.admission;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.senior.phonerush.config.PhoneRushProperties;

/**
 * The two admission lanes. Separate lanes are a bulkhead: reads can saturate their own permits without taking any
 * checkout permit, so the money path keeps protected capacity. UNBOUNDED mode is refused unless lab mode is on, because it
 * removes the protection on purpose.
 */
@Component
public class Admission {

    private final AdmissionGate checkout;
    private final AdmissionGate read;

    public Admission(PhoneRushProperties props) {
        AdmissionGate.Mode mode = switch (props.admission().mode().toLowerCase(Locale.ROOT)) {
            case "bounded" -> AdmissionGate.Mode.BOUNDED;
            case "unbounded" -> AdmissionGate.Mode.UNBOUNDED;
            default -> throw new IllegalStateException(
                    "phonerush.admission.mode must be bounded or unbounded, was: " + props.admission().mode());
        };
        if (mode == AdmissionGate.Mode.UNBOUNDED && !props.lab().enabled()) {
            throw new IllegalStateException(
                    "phonerush.admission.mode=unbounded is a flawed lab baseline and requires phonerush.lab.enabled=true");
        }
        PhoneRushProperties.Lane c = props.admission().checkout();
        PhoneRushProperties.Lane r = props.admission().read();
        this.checkout = new AdmissionGate("checkout", mode, c.maxConcurrent(), c.maxQueue(), c.maxWaitMs());
        this.read = new AdmissionGate("read", mode, r.maxConcurrent(), r.maxQueue(), r.maxWaitMs());
    }

    public AdmissionGate checkout() {
        return checkout;
    }

    public AdmissionGate read() {
        return read;
    }
}
