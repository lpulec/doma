package cz.pulec.doma.adapters.in.web.security;

import cz.pulec.doma.adapters.in.web.api.model.ProblemCode;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, AuthTokens authTokens, JsonMapper jsonMapper,
			ObjectProvider<GoogleSignIn> googleSignIn) throws Exception {
		http.authorizeHttpRequests(requests -> requests
				.requestMatchers("/api/health", "/api/auth/**").permitAll()
				.anyRequest().authenticated());
		http.addFilterBefore(new SignInCookieFilter(authTokens), AnonymousAuthenticationFilter.class);
		http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		// The token travels in the XSRF-TOKEN cookie and returns in the X-XSRF-TOKEN header.
		http.csrf(CsrfConfigurer::spa);
		http.requestCache(RequestCacheConfigurer::disable);
		var problems = new ProblemWriter(jsonMapper);
		http.exceptionHandling(exceptions -> exceptions
				.authenticationEntryPoint((request, response, exception) ->
						problems.write(response, HttpStatus.UNAUTHORIZED, ProblemCode.UNAUTHENTICATED))
				.accessDeniedHandler((request, response, exception) ->
						problems.write(response, HttpStatus.FORBIDDEN, ProblemCode.FORBIDDEN)));
		googleSignIn.ifAvailable(google -> google.addTo(http));
		return http.build();
	}

}
