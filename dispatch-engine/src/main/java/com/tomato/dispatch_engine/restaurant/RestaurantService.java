package com.tomato.dispatch_engine.restaurant;

import com.tomato.dispatch_engine.user.Role;
import com.tomato.dispatch_engine.user.User;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class RestaurantService {

    private RestaurantRepository restaurantRepository;

    public RestaurantService(RestaurantRepository restaurantRepository)
    {
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public Restaurant registerRestaurant(User user,String name,Double latitude,Double longitude)
    {
        if(user.getRole() != Role.RESTAURANT)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid user type");
        }

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid restaurant location"
            );
        }

        Restaurant restaurant = new Restaurant();
        restaurant.setName(name);
        restaurant.setUserId(user.getId());
        restaurant.setLatitude(latitude);
        restaurant.setLongitude(longitude);

        restaurantRepository.save(restaurant);

        return restaurant;
    }

    @Transactional(readOnly = true)
    public Restaurant getByUserId(UUID user_id)
    {
        return restaurantRepository.findByUserId(user_id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Restaurant not found"));
    }

    @Transactional(readOnly = true)
    public Restaurant getRestaurantById(UUID id)
    {
        return restaurantRepository.findById(id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Restaurant Not Found"));
    }
}
