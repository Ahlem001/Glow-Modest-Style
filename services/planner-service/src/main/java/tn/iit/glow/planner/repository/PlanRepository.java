package tn.iit.glow.planner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.glow.planner.entity.Plan;

public interface PlanRepository extends JpaRepository<Plan, Long> {
}
