package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.VolunteerShift;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VolunteerShiftRepository extends JpaRepository<VolunteerShift, Long> {

	@Query("SELECT DISTINCT s FROM VolunteerShift s JOIN s.causeTags t WHERE LOWER(t) = LOWER(:tag)")
	List<VolunteerShift> findDistinctByTag(@Param("tag") String tag);

	List<VolunteerShift> findByOwner_Id(Long ownerId);

}
