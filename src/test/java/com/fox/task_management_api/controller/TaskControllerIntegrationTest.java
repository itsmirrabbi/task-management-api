package com.fox.task_management_api.controller;

import com.fox.task_management_api.model.User;
import com.fox.task_management_api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class TaskControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;

    @Test
    void createTask_withoutToken_shouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "home work",
                                    "description": "due"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));
    }

    @Test
    void createTask_withAuthenticatedUser_shouldReturnCreated() throws Exception {

        User userEntity = new User();
        userEntity.setUsername("testuser");
        userEntity.setPassword("password");

        userRepository.save(userEntity);

        mockMvc.perform(post("/tasks")
                        .with(user("testuser"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Integration test task",
                                    "description": "Task created during integration testing"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Integration test task"))
                .andExpect(jsonPath("$.description")
                        .value("Task created during integration testing"))
                .andExpect(jsonPath("$.completed")
                        .value(false));
    }


    @Test
    void createTask_withInvalidTitle_shouldReturnBadRequest() throws Exception {

        mockMvc.perform(post("/tasks")
                        .with(user("testuser"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "",
                                    "description": "Testing validation"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("title")
                ))
                .andExpect(jsonPath("$.path").value("/tasks"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void getMyTasks_withAuthenticatedUser_shouldReturnTasks() throws Exception {

        // Create a test user
        User userEntity = new User();
        userEntity.setUsername("gettasks-user");
        userEntity.setPassword("password");

        userRepository.save(userEntity);

        // Create a task for this user
        mockMvc.perform(post("/tasks")
                        .with(user("gettasks-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "My first task",
                                    "description": "Testing GET tasks endpoint"
                                }
                                """))
                .andExpect(status().isCreated());

        // Retrieve the user's tasks
        mockMvc.perform(get("/tasks")
                        .with(user("gettasks-user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("My first task"))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Testing GET tasks endpoint"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void getMyTasks_shouldReturnOnlyAuthenticatedUsersTasks() throws Exception {

        // Create Alice
        User alice = new User();
        alice.setUsername("alice");
        alice.setPassword("password");
        userRepository.save(alice);

        // Create Bob
        User bob = new User();
        bob.setUsername("bob");
        bob.setPassword("password");
        userRepository.save(bob);

        // Alice creates a task
        mockMvc.perform(post("/tasks")
                        .with(user("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Alice's task",
                                    "description": "Private task"
                                }
                                """))
                .andExpect(status().isCreated());

        // Bob creates a task
        mockMvc.perform(post("/tasks")
                        .with(user("bob"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Bob's task",
                                    "description": "Private task"
                                }
                                """))
                .andExpect(status().isCreated());

        // Alice retrieves her tasks
        mockMvc.perform(get("/tasks")
                        .with(user("alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Alice's task"));
    }

    @Test
    void getMyTasks_withPagination_shouldReturnCorrectPage() throws Exception {

        User testUser = new User();
        testUser.setUsername("pagination-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        // Create first task
        mockMvc.perform(post("/tasks")
                        .with(user("pagination-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "First task",
                                    "description": "First task description"
                                }
                                """))
                .andExpect(status().isCreated());

        // Create second task
        mockMvc.perform(post("/tasks")
                        .with(user("pagination-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Second task",
                                    "description": "Second task description"
                                }
                                """))
                .andExpect(status().isCreated());

        // Request page 0 with size 1
        mockMvc.perform(get("/tasks")
                        .with(user("pagination-user"))
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void getMyTasks_withCompletedFilter_shouldReturnOnlyCompletedTasks()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("filter-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        // Create a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("filter-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Completed task",
                                    "description": "Testing completed filter"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        // Retrieve the generated task ID
        String response = result.getResponse().getContentAsString();
        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(response, "$.id"))
                .longValue();

        // Mark the task as completed
        mockMvc.perform(put("/tasks/" + taskId)
                        .with(user("filter-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Completed task",
                                    "description": "Testing completed filter",
                                    "completed": true
                                }
                                """))
                .andExpect(status().isOk());

        // Create another incomplete task
        mockMvc.perform(post("/tasks")
                        .with(user("filter-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Incomplete task",
                                    "description": "Still pending"
                                }
                                """))
                .andExpect(status().isCreated());

        // Retrieve only completed tasks
        mockMvc.perform(get("/tasks")
                        .with(user("filter-user"))
                        .param("completed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Completed task"))
                .andExpect(jsonPath("$.content[0].completed")
                        .value(true));
    }

    @Test
    void getMyTasks_withInvalidSortField_shouldReturnBadRequest()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("sorting-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(get("/tasks")
                        .with(user("sorting-user"))
                        .param("sortBy", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid sort field"));
    }


    @Test
    void getMyTasks_withInvalidSortDirection_shouldReturnBadRequest()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("direction-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(get("/tasks")
                        .with(user("direction-user"))
                        .param("sortBy", "createdAt")
                        .param("direction", "random"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid sort direction"));
    }

    @Test
    void getMyTasks_withZeroPageSize_shouldReturnBadRequest()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("pagination-error-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(get("/tasks")
                        .with(user("pagination-error-user"))
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyTasks_withNegativePage_shouldReturnBadRequest()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("negative-page-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(get("/tasks")
                        .with(user("negative-page-user"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Page number cannot be negative"));
    }

    @Test
    void getTaskById_withAuthenticatedUser_shouldReturnTask()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("get-task-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        // Create a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("get-task-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Find my task",
                                    "description": "Testing GET task by ID"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        // Extract task ID safely
        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Retrieve task by ID
        mockMvc.perform(get("/tasks/" + taskId)
                        .with(user("get-task-user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("Find my task"))
                .andExpect(jsonPath("$.description")
                        .value("Testing GET task by ID"));
    }

    @Test
    void getTaskById_ownedByAnotherUser_shouldReturnNotFound()
            throws Exception {

        // Create Alice
        User alice = new User();
        alice.setUsername("alice-owner");
        alice.setPassword("password");
        userRepository.save(alice);

        // Create Bob
        User bob = new User();
        bob.setUsername("bob-owner");
        bob.setPassword("password");
        userRepository.save(bob);

        // Alice creates a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("alice-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Alice private task",
                                    "description": "Only Alice should access this"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Bob tries to access Alice's task
        mockMvc.perform(get("/tasks/" + taskId)
                        .with(user("bob-owner")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    void deleteTask_withAuthenticatedOwner_shouldReturnOk()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("delete-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        // Create a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("delete-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Task to delete",
                                    "description": "Testing delete endpoint"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Delete the task
        mockMvc.perform(delete("/tasks/" + taskId)
                        .with(user("delete-user")))
                .andExpect(status().isOk())
                .andExpect(content().string("Task deleted successfully"));

        // Verify that the task no longer exists
        mockMvc.perform(get("/tasks/" + taskId)
                        .with(user("delete-user")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_ownedByAnotherUser_shouldReturnNotFound()
            throws Exception {

        // Create Alice
        User alice = new User();
        alice.setUsername("alice-delete");
        alice.setPassword("password");
        userRepository.save(alice);

        // Create Bob
        User bob = new User();
        bob.setUsername("bob-delete");
        bob.setPassword("password");
        userRepository.save(bob);

        // Alice creates a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("alice-delete"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Alice private task",
                                    "description": "Bob must not delete this"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Bob attempts to delete Alice's task
        mockMvc.perform(delete("/tasks/" + taskId)
                        .with(user("bob-delete")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));

        // Verify Alice's task still exists
        mockMvc.perform(get("/tasks/" + taskId)
                        .with(user("alice-delete")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alice private task"));
    }

    @Test
    void updateTask_withAuthenticatedOwner_shouldReturnUpdatedTask()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("update-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        // Create a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("update-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Original task",
                                    "description": "Original description"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Update the task
        mockMvc.perform(put("/tasks/" + taskId)
                        .with(user("update-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Updated task",
                                    "description": "Updated description",
                                    "completed": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("Updated task"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void updateTask_ownedByAnotherUser_shouldReturnNotFound()
            throws Exception {

        // Create Alice
        User alice = new User();
        alice.setUsername("alice-update");
        alice.setPassword("password");
        userRepository.save(alice);

        // Create Bob
        User bob = new User();
        bob.setUsername("bob-update");
        bob.setPassword("password");
        userRepository.save(bob);

        // Alice creates a task
        MvcResult result = mockMvc.perform(post("/tasks")
                        .with(user("alice-update"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Alice private task",
                                    "description": "Original description"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long taskId = ((Number) com.jayway.jsonpath.JsonPath
                .read(result.getResponse().getContentAsString(), "$.id"))
                .longValue();

        // Bob attempts to update Alice's task
        mockMvc.perform(put("/tasks/" + taskId)
                        .with(user("bob-update"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Hacked task",
                                    "description": "Modified by Bob",
                                    "completed": true
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));

        // Verify Alice's original task remains unchanged
        mockMvc.perform(get("/tasks/" + taskId)
                        .with(user("alice-update")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alice private task"))
                .andExpect(jsonPath("$.description")
                        .value("Original description"))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void updateTask_withNonexistentId_shouldReturnNotFound()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("missing-task-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(put("/tasks/999999")
                        .with(user("missing-task-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Updated task",
                                    "description": "Testing nonexistent task",
                                    "completed": true
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    void deleteTask_withNonexistentId_shouldReturnNotFound()
            throws Exception {

        User testUser = new User();
        testUser.setUsername("missing-delete-user");
        testUser.setPassword("password");
        userRepository.save(testUser);

        mockMvc.perform(delete("/tasks/999999")
                        .with(user("missing-delete-user")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }


}
