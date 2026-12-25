package com.devtrack.repository;

import com.devtrack.model.Project;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ProjectRepository extends MongoRepository<Project, String> {
    List<Project> findByOwnerUsernameOrMemberUsernamesContaining(String ownerUsername, String memberUsername);
}
