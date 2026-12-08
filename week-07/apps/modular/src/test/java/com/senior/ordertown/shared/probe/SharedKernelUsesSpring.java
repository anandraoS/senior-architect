package com.senior.ordertown.shared.probe;

import org.springframework.util.StringUtils;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the shared kernel (outside
 * {@code shared.web}) that calls a Spring utility: the kernel stops being plain Java.
 *
 * <p>Violates MR4 (the shared kernel has no org.springframework, tools.jackson or jakarta dependency, rule
 * {@code ArchitectureRules.mr4SharedKernelIsFrameworkFree}). Used only by {@code ModuleBoundaryViolationProbeTest}.
 */
public final class SharedKernelUsesSpring {

    private SharedKernelUsesSpring() {
    }

    /** Calls Spring's {@code StringUtils}, so that the dependency is a real call in the class file. */
    public static boolean isBlank(String text) {
        return !StringUtils.hasText(text);
    }
}
