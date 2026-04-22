package tn.stadna.project.entities.store;

import jakarta.persistence.*;
import tn.stadna.project.entities.User;

@Entity
@Table(name = "wishlists")
public class Wishlist {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne
        @JoinColumn(name = "user_id", nullable = false)
        private User user;

        @ManyToOne
        @JoinColumn(name = "product_id", nullable = false)
        private Product product;

        public Wishlist() {}

        public Wishlist(User user, Product product) {
            this.user = user;
            this.product = product;
        }

        public Long getId() { return id; }
        public User getUser() { return user; }
        public void setUser(User user) { this.user = user; }
        public Product getProduct() { return product; }
        public void setProduct(Product product) { this.product = product; }
}

