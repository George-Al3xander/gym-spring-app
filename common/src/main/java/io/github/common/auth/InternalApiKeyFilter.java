package io.github.common.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private final String apiKeyHeaderKey;
    private final String expectedApiKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        final String apiKeyRequest = request.getHeader(apiKeyHeaderKey);
        
        if (apiKeyRequest == null
                || apiKeyRequest.isBlank()
                || !apiKeyRequest.equals(expectedApiKey)) {

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid or missing internal API key"
            );
            return;
        }

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("INTERNAL_SERVICE"));
        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken("internal-communication", null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authToken);
        chain.doFilter(request, response);

    }
}
