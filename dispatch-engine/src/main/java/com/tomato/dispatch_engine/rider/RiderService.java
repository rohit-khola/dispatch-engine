package com.tomato.dispatch_engine.rider;

import com.tomato.dispatch_engine.user.Role;
import com.tomato.dispatch_engine.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class RiderService {

    private RiderRepository riderRepository;

    public RiderService(RiderRepository riderRepository)
    {
        this.riderRepository = riderRepository;
    }

    @Transactional
    public Rider createRider(User user,int capacity)
    {
        if(user.getRole() != Role.RIDER)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid user role");
        }

        if(capacity <= 0)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Capacity must be positive");
        }

        Rider rider = new Rider();

        rider.setUserId(user.getId());
        rider.setCapacity(capacity);
        rider.setActiveOrders(0);
        rider.setReservedSlots(0);

        riderRepository.save(rider);

        return rider;
    }

    @Transactional(readOnly = true)
    public Rider getRiderById(UUID id)
    {
        return riderRepository.findById(id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Rider not found"));
    }

    @Transactional(readOnly = true)
    public Rider getRiderByUserId(UUID id)
    {
        return riderRepository.findByUserId(id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"Rider not found"));
    }

}
