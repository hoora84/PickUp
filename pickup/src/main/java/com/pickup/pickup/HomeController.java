
package com.pickup.pickup;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

     private static final Logger logger =
            LoggerFactory.getLogger(HomeController.class);

    @GetMapping("/")
    public String home() {

        try {
            logger.debug("Loading home page...");
            return "index";

        } catch (Exception e) {
            logger.error("Error while loading home page", e);
            throw e;
        }
    }

    @GetMapping("/signup")
    public String signup() {
        logger.info("Signup page request received");

        try {
            logger.debug("Loading signup page...");
            return "signup";

        } catch (Exception e) {
            logger.error("Error while loading signup page", e);
            throw e;
        }
    }
}
