package com.shopsphere.bootstrap;

import com.shopsphere.config.AppProperties;
import com.shopsphere.product.Product;
import com.shopsphere.product.ProductRepository;
import com.shopsphere.user.Role;
import com.shopsphere.user.User;
import com.shopsphere.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the admin account and a demo catalogue on first start (only when the tables are empty). */
@Component
@Order(1)
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final ProductRepository products;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public DataSeeder(UserRepository users, ProductRepository products, PasswordEncoder encoder, AppProperties props) {
        this.users = users;
        this.products = products;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedAdmin();
        seedProducts();
    }

    private void seedAdmin() {
        String email = props.admin().email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            return;
        }
        User admin = new User();
        admin.setName("Store Admin");
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode(props.admin().password()));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created admin account: {}", email);
        if ("Admin@123".equals(props.admin().password())) {
            log.warn("The admin account uses the DEFAULT password. Set ADMIN_PASSWORD before exposing the site publicly!");
        }
    }

    private void seedProducts() {
        if (products.count() > 0) {
            return;
        }
        products.saveAll(List.of(
            p("Aero Pro Wireless Earbuds", "Aerotune", "Electronics", "2499", 40, 4.4,
              "True wireless earbuds with active noise cancellation, 30-hour total battery life with the case, touch controls and IPX4 sweat resistance. Great for commuting and workouts."),
            p("PulseFit Smartwatch S2", "PulseFit", "Electronics", "3999", 25, 4.2,
              "1.7 inch AMOLED smartwatch with heart-rate and SpO2 tracking, sleep monitoring, 100+ sports modes, GPS and up to 7 days of battery life."),
            p("VoltCharge 65W GaN Charger", "VoltCharge", "Electronics", "1499", 60, 4.6,
              "Compact 65W GaN fast charger with two USB-C ports and one USB-A port. Charges a laptop and a phone at the same time."),
            p("Nimbus 20000mAh Power Bank", "Nimbus", "Electronics", "1899", 35, 4.3,
              "20000mAh power bank with 22.5W fast charging, dual outputs and a digital battery display. Airline-safe and pocket friendly for long trips."),
            p("ClearView 27-inch 4K Monitor", "ClearView", "Electronics", "17999", 8, 4.5,
              "27 inch 4K IPS monitor with 99% sRGB, HDR support, adjustable stand and USB-C connectivity. Ideal for designers, developers and home offices."),
            p("Urban Trail Running Shoes", "StrideCo", "Fashion", "2999", 50, 4.3,
              "Lightweight breathable running shoes with a cushioned sole and strong grip for roads and light trails. Available in sizes 6 to 11."),
            p("Classic Fit Cotton Shirt", "Linen & Loom", "Fashion", "1299", 70, 4.1,
              "Soft 100 percent cotton full-sleeve shirt with a classic fit. Easy to iron, suitable for office and casual wear."),
            p("StormShield Rain Jacket", "Nordway", "Fashion", "2499", 30, 4.4,
              "Waterproof, windproof and packable rain jacket with taped seams and an adjustable hood. Perfect for monsoon commutes and treks."),
            p("Everyday Canvas Backpack 25L", "Wanderly", "Fashion", "1799", 45, 4.5,
              "Durable 25 litre canvas backpack with a padded laptop sleeve up to 15.6 inches, water-resistant base and multiple organiser pockets."),
            p("BrewMaster Electric Kettle 1.8L", "HomeNest", "Home & Kitchen", "1199", 55, 4.2,
              "1.8 litre stainless steel electric kettle with auto shut-off, boil-dry protection and a cordless 360 degree base. Boils water in about 4 minutes."),
            p("ChefEdge Non-Stick Cookware Set (5 pcs)", "ChefEdge", "Home & Kitchen", "3499", 20, 4.4,
              "Five-piece induction-friendly non-stick cookware set with a kadai, frying pan, tawa, saucepan and glass lids. PFOA free with cool-touch handles."),
            p("AirPure HEPA Air Purifier", "AirPure", "Home & Kitchen", "8999", 12, 4.5,
              "True HEPA air purifier for rooms up to 400 sq ft. Removes 99.97 percent of dust, pollen and PM2.5 particles, with a quiet night mode and filter-change indicator."),
            p("CozyNest Memory Foam Pillow (Set of 2)", "CozyNest", "Home & Kitchen", "1599", 40, 4.3,
              "Set of two contoured memory foam pillows with cooling gel and a washable cover. Supports the neck and helps reduce morning stiffness."),
            p("FlexGrip Yoga Mat 6mm", "FlexGrip", "Sports & Fitness", "899", 80, 4.4,
              "6 mm thick anti-slip yoga mat with a carry strap. Cushions joints during yoga, pilates and floor workouts."),
            p("IronCore Adjustable Dumbbells (20 kg)", "IronCore", "Sports & Fitness", "4999", 15, 4.6,
              "Adjustable dumbbell pair that goes from 2 kg to 20 kg total with a quick-lock dial. Replaces a whole rack for home workouts."),
            p("The Pragmatic Coder", "Bluepine Press", "Books", "599", 100, 4.7,
              "A practical guide to writing clean, maintainable software, with real-world examples on testing, debugging and code reviews. Written for beginners and working developers."),
            p("Spice Route: Regional Indian Cooking", "Bluepine Press", "Books", "749", 60, 4.6,
              "Over 120 tested regional recipes from across India with step-by-step photos, pantry guides and tips for balancing spices at home."),
            p("GlowRoot Vitamin C Face Serum 30ml", "GlowRoot", "Beauty & Personal Care", "649", 90, 4.2,
              "Lightweight 10 percent vitamin C serum with hyaluronic acid that brightens dull skin and fades dark spots. Dermatologically tested, suitable for daily use."),
            p("SilkTouch Electric Trimmer", "SilkTouch", "Beauty & Personal Care", "1399", 50, 4.3,
              "Cordless trimmer with 20 length settings, titanium-coated blades and 90 minutes of runtime on a 1 hour charge. Washable head for easy cleaning.")
        ));
        log.info("Seeded {} demo products", products.count());
    }

    private static Product p(String name, String brand, String category, String price, int stock, double rating, String desc) {
        return new Product(name, brand, category, new BigDecimal(price), stock, rating, desc);
    }
}
