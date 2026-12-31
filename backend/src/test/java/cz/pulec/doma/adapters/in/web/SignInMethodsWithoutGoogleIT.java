package cz.pulec.doma.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import cz.pulec.doma.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SignInMethodsWithoutGoogleIT {

	@Autowired
	private MockMvcTester mvc;

	@Test
	@DisplayName("The one where Google is not configured in development and is not offered.")
	void missingGoogleIsNotOffered() {
		var response = mvc.get().uri("/api/auth/methods").exchange();

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"methods":[]}""");
	}

}
