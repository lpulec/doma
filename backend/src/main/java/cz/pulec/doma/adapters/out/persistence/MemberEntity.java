package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.domain.model.MemberAccess;
import cz.pulec.doma.domain.model.MemberRole;
import cz.pulec.doma.domain.model.MemberType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "member")
@Getter
@Setter
public class MemberEntity {

	@Id
	private UUID id;

	private UUID userId;

	private String name;

	@Enumerated(EnumType.STRING)
	private MemberType type;

	@Enumerated(EnumType.STRING)
	private MemberRole role;

	private String email;

	@Enumerated(EnumType.STRING)
	private MemberAccess access;

	/** Empty until the member is saved for the first time. */
	@Version
	private Long version;

}
