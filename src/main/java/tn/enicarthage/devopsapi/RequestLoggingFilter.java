package tn.enicarthage.devopsapi;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** One structured log line per API request: method, path, status and duration. */
@Component
class RequestLoggingFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return request.getRequestURI().startsWith("/actuator"); // skip probes and scrapes
	}

	@Override
	protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
			throws ServletException, IOException {
		res.setHeader("X-Content-Type-Options", "nosniff"); // security headers flagged by ZAP
		res.setHeader("Cross-Origin-Resource-Policy", "same-origin");
		long start = System.nanoTime();
		int status = 500; // stays 500 if the handler throws
		try {
			chain.doFilter(req, res);
			status = res.getStatus();
		} finally {
			String path = req.getRequestURI().replaceAll("\\R", ""); // strip line breaks: no forged log lines
			log.atLevel(status >= 500 ? Level.ERROR : status >= 400 ? Level.WARN : Level.INFO)
					.addKeyValue("http.method", req.getMethod())
					.addKeyValue("http.path", path)
					.addKeyValue("http.status", status)
					.addKeyValue("duration_ms", (System.nanoTime() - start) / 1_000_000)
					.log("{} {} {}", req.getMethod(), path, status);
		}
	}
}
