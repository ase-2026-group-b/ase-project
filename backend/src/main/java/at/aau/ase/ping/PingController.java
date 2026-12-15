package at.aau.ase.ping;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Minimal endpoint used by the clients to verify that the backend is reachable.
 */
@RestController
@RequestMapping("/api/ping")
public class PingController {

    @GetMapping
    public PingResponse ping() {
        return new PingResponse("ok");
    }

    public record PingResponse(String status) {
    }
}
