package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

	Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

	@Query("SELECT DISTINCT p FROM OrganizerProfile p JOIN p.causes c WHERE LOWER(c) = LOWER(:tag)")
	List<OrganizerProfile> findDistinctByTag(@Param("tag") String tag);

}
