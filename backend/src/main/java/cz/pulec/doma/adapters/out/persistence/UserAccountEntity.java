package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "app_user")
@Getter
@Setter
public class UserAccountEntity {

	@Id
	private UUID id;

	private String email;

	private String googleSubject;

}
