package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OptimisticLock;

@Entity
@Table(name = "household")
@Getter
@Setter
public class HouseholdEntity {

	@Id
	private UUID id;

	private String name;

	/** Empty until the household is saved for the first time. */
	@Version
	private Long version;

	// Members have no reference back, the household is always saved and loaded as a whole.
	// Changing the list does not increase the version, only losing an administrator does.
	@OptimisticLock(excluded = true)
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "household_id", nullable = false, updatable = false)
	private List<MemberEntity> members = new ArrayList<>();

}
