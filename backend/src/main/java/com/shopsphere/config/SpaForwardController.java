package com.shopsphere.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Only used when the React build is copied into src/main/resources/static
 * (single-JAR deployment, see README). Forwards client-side routes such as
 * /product/5 or /cart to index.html. API routes are matched first because
 * literal mappings always win over these generic patterns.
 */
@Controller
public class SpaForwardController {

    @GetMapping({"/", "/{p1:[^.]*}", "/{p1:[^.]*}/{p2:[^.]*}"})
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
