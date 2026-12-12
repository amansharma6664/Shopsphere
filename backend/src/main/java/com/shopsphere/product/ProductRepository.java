package com.shopsphere.product;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Empty strings mean "no filter". */
    @Query("select p from Product p where (:category = '' or p.category = :category) "
            + "and (:q = '' or lower(p.name) like lower(concat('%', :q, '%')) "
            + "or lower(p.description) like lower(concat('%', :q, '%')) "
            + "or lower(p.brand) like lower(concat('%', :q, '%'))) "
            + "order by p.rating desc, p.id asc")
    List<Product> search(@Param("category") String category, @Param("q") String q);

    @Query("select distinct p.category from Product p order by p.category")
    List<String> findCategories();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);
}
