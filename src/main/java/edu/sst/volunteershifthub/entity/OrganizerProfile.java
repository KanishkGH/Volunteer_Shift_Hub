package edu.sst.volunteershifthub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(
	name = "organizer_profiles",
	uniqueConstraints = @UniqueConstraint(name = "uk_organizer_profile_email", columnNames = "email")
)
public class OrganizerProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(nullable = false, unique = true, length = 255)
	private String email;

	@Column(nullable = false, length = 1000)
	private String mission;

	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(
		name = "organizer_profile_causes",
		joinColumns = @JoinColumn(name = "organizer_profile_id")
	)
	@Column(name = "cause", nullable = false, length = 100)
	private Set<String> causes = new LinkedHashSet<>();

	@OneToMany(mappedBy = "owner", fetch = FetchType.LAZY)
	private List<VolunteerShift> shifts = new ArrayList<>();

	public OrganizerProfile() {
	}

	public OrganizerProfile(String name, String email, String mission, Set<String> causes) {
		this.name = name;
		this.email = email;
		this.mission = mission;
		this.causes = new LinkedHashSet<>(causes);
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getMission() {
		return mission;
	}

	public void setMission(String mission) {
		this.mission = mission;
	}

	public Set<String> getCauses() {
		return causes;
	}

	public void setCauses(Set<String> causes) {
		this.causes = new LinkedHashSet<>(causes);
	}

	public List<VolunteerShift> getShifts() {
		return shifts;
	}

}
