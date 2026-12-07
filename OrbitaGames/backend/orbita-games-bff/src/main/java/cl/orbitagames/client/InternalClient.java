package cl.orbitagames.client;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

public interface InternalClient {

    ResponseEntity<String> execute(HttpMethod method, String path, Object payload, String memberSub);
}
