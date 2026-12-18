package com.foodordering.repo;

import com.foodordering.model.CustomerOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findTop20ByOrderByIdDesc();
}
