package com.example.kursinisbackend.repos;

import com.example.kursinisbackend.model.FoodOrder;
import com.example.kursinisbackend.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface OrdersRepo extends JpaRepository<FoodOrder, Integer> {
    
    // Get orders by buyer ID
    List<FoodOrder> getFoodOrdersByBuyer_Id(int id);
    
    // Get orders by restaurant ID
    List<FoodOrder> findByRestaurantId(int restaurantId);
    
    // Get orders by driver ID
    List<FoodOrder> findByDriverId(int driverId);
    
    // Get orders by status
    List<FoodOrder> findByOrderStatus(OrderStatus status);
    
    // Get orders by restaurant and status
    List<FoodOrder> findByRestaurantIdAndOrderStatus(int restaurantId, OrderStatus status);
    
    // Filter orders (Requirement 4 - filtering for restaurants)
    @Query("SELECT o FROM FoodOrder o WHERE " +
           "(:restaurantId IS NULL OR o.restaurant.id = :restaurantId) AND " +
           "(:status IS NULL OR o.orderStatus = :status) AND " +
           "(:buyerId IS NULL OR o.buyer.id = :buyerId) AND " +
           "(:dateFrom IS NULL OR o.dateCreated >= :dateFrom) AND " +
           "(:dateTo IS NULL OR o.dateCreated <= :dateTo)")
    List<FoodOrder> findWithFilters(@Param("restaurantId") Integer restaurantId,
                                     @Param("status") OrderStatus status,
                                     @Param("buyerId") Integer buyerId,
                                     @Param("dateFrom") LocalDate dateFrom,
                                     @Param("dateTo") LocalDate dateTo);
    
    // Get orders available for drivers (status = SEEN_BY_STAFF and no driver assigned)
    @Query("SELECT o FROM FoodOrder o WHERE o.orderStatus = :status AND o.driver IS NULL")
    List<FoodOrder> findAvailableForPickup(@Param("status") OrderStatus status);
    
    // Get active orders for a driver (IN_DELIVERY status)
    @Query("SELECT o FROM FoodOrder o WHERE o.driver.id = :driverId AND o.orderStatus = :status")
    List<FoodOrder> findActiveOrdersForDriver(@Param("driverId") int driverId, 
                                               @Param("status") OrderStatus status);
}
