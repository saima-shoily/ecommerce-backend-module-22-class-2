package com.example.ecommerce.backend.cart.entity;

import com.example.ecommerce.backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "carts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@NamedEntityGraph(
        name = "Cart.withItems",
        attributeNodes = @NamedAttributeNode("items")
)
public class Cart extends BaseEntity {

    /**
     * Cart owner user id.
     */
    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    /**
     * Cart items.
     */
    @Builder.Default
    @OneToMany(
            mappedBy = "cart",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<CartItem> items = new ArrayList<>();
}