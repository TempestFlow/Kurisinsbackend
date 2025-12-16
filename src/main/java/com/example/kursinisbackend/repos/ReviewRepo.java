package com.example.kursinisbackend.repos;

import com.example.kursinisbackend.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepo extends JpaRepository<Review, Integer> {
    
    // Find reviews where user is the one being reviewed (feedbackUser)
    List<Review> findByFeedbackUserId(int userId);
    
    // Find reviews written by a user (commentOwner)
    List<Review> findByCommentOwnerId(int userId);
    
    // Find reviews for a chat
    List<Review> findByChatId(int chatId);
}
