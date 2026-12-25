package com.tomato.dispatch_engine.evaluation;

import com.tomato.dispatch_engine.auth.JwtService;
import com.tomato.dispatch_engine.evaluation.record.Actor;
import com.tomato.dispatch_engine.evaluation.record.RiderActor;
import com.tomato.dispatch_engine.restaurant.Restaurant;
import com.tomato.dispatch_engine.restaurant.RestaurantService;
import com.tomato.dispatch_engine.rider.Rider;
import com.tomato.dispatch_engine.rider.RiderService;
import com.tomato.dispatch_engine.user.Role;
import com.tomato.dispatch_engine.user.User;
import com.tomato.dispatch_engine.user.UserRepository;
import com.tomato.dispatch_engine.user.UserService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnProperty(
        name = "app.eval.enabled",
        havingValue = "true"
)
public class EvalService {

    private UserService userService;
    private RestaurantService restaurantService;
    private RiderService riderService;
    private UserRepository userRepository;
    private JwtService jwtService;

    public EvalService(UserService userService,RestaurantService restaurantService,RiderService riderService,UserRepository userRepository,JwtService jwtService)
    {
        this.userService = userService;
        this.restaurantService = restaurantService;
        this.riderService = riderService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public EvalResponse registerUser(EvalRequest request)
    {
        List<Actor> customers = new ArrayList<>();
        List<Actor> restaurants = new ArrayList<>();
        List<RiderActor> riders = new ArrayList<>();

        for(int i = 0; i < request.riders(); i++)
        {
            Role role = Role.RIDER;
            User user = createUser(role);

            Rider rider = riderService.createRider(user,request.riderCapacity());

            RiderActor rider1 = new RiderActor(rider.getId(),jwtService.generateToken(user),rider.getCapacity());
            riders.add(rider1);
        }

        for(int i = 0; i < request.restaurants(); i++)
        {
            Role role = Role.RESTAURANT;
            User user = createUser(role);

            Restaurant restaurant = restaurantService.registerRestaurant(user,"Eval Restaurant" + i,request.near().latitude(),request.near().longitude());

            Actor rest = new Actor(restaurant.getId(),jwtService.generateToken(user));
            restaurants.add(rest);
        }

        for(int i = 0; i < request.customers(); i++)
        {
            Role role = Role.CUSTOMER;
            User user = createUser(role);

            Actor customer = new Actor(user.getId(),jwtService.generateToken(user));
            customers.add(customer);
        }

        return new EvalResponse(riders,restaurants,customers);
    }

    private User createUser(Role role)
    {
        return userService.createUser("Eval" + role.name(), "eval_" + UUID.randomUUID().toString() +"_" + role.name().toLowerCase() + "@gmail.com", UUID.randomUUID().toString(), role);
    }
}
