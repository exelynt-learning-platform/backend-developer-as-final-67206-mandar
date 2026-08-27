package com.example.booking.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.booking.entity.Reservation;
import com.example.booking.entity.ReservationStatus;
import com.example.booking.entity.Resource;
import com.example.booking.entity.ResourceType;
import com.example.booking.entity.Role;
import com.example.booking.entity.User;
import com.example.booking.repository.ReservationRepository;
import com.example.booking.repository.ResourceRepository;
import com.example.booking.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Value("${app.seed.admin-password}")
    private String adminPassword;

    @Value("${app.seed.user-password}")
    private String userPassword;

    @Bean
    CommandLineRunner seed(
            UserRepository users,
            ResourceRepository resources,
            ReservationRepository reservations,
            PasswordEncoder encoder) {

        return args -> {

            // Create default ADMIN user
            if (!users.existsByUsername("admin")) {

                User admin = new User();

                admin.setUsername("admin");
                admin.setEmail("admin@example.com");
                admin.setPassword(encoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);

                users.save(admin);
            }

            // Create default USER
            if (!users.existsByUsername("user")) {

                User user = new User();

                user.setUsername("user");
                user.setEmail("user@example.com");
                user.setPassword(encoder.encode(userPassword));
                user.setRole(Role.USER);

                users.save(user);
            }

            // Create default resources
            if (resources.count() == 0) {

                Resource room = new Resource();

                room.setName("Conference Room A");
                room.setDescription("10-person meeting room");
                room.setType(ResourceType.ROOM);
                room.setPrice(new BigDecimal("500.00"));
                room.setAvailable(true);

                resources.save(room);


                Resource car = new Resource();

                car.setName("Company Car");
                car.setDescription("Pool vehicle");
                car.setType(ResourceType.VEHICLE);
                car.setPrice(new BigDecimal("1500.00"));
                car.setAvailable(true);

                resources.save(car);


                Resource projector = new Resource();

                projector.setName("Projector");
                projector.setDescription("HD projector");
                projector.setType(ResourceType.EQUIPMENT);
                projector.setPrice(new BigDecimal("300.00"));
                projector.setAvailable(true);

                resources.save(projector);
            }

            // Create sample reservation
            if (reservations.count() == 0) {

                User user = users.findByUsername("user")
                        .orElseThrow();

                Resource resource = resources.findAll()
                        .get(0);

                LocalDateTime startTime = LocalDateTime.now()
                        .plusDays(1)
                        .withHour(10)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

                LocalDateTime endTime = LocalDateTime.now()
                        .plusDays(1)
                        .withHour(12)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

                Reservation reservation = new Reservation();

                reservation.setUser(user);
                reservation.setResource(resource);
                reservation.setStartTime(startTime);
                reservation.setEndTime(endTime);
                reservation.setPrice(resource.getPrice());
                reservation.setStatus(ReservationStatus.CONFIRMED);

                reservations.save(reservation);
            }
        };
    }
}