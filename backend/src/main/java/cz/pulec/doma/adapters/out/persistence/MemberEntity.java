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

@Entity
@Table(name = "member")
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

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public MemberType getType() {
		return type;
	}

	public void setType(MemberType type) {
		this.type = type;
	}

	public MemberRole getRole() {
		return role;
	}

	public void setRole(MemberRole role) {
		this.role = role;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public MemberAccess getAccess() {
		return access;
	}

	public void setAccess(MemberAccess access) {
		this.access = access;
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(Long version) {
		this.version = version;
	}

}
