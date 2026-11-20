
package com.finance.financialplanner;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BackendStatusController {

    @GetMapping("/api/status")
    public String status() {
        return "Backend Connected";
    }
}
