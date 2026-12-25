package com.tomato.dispatch_engine.evaluation;

import com.tomato.dispatch_engine.evaluation.record.Actor;
import com.tomato.dispatch_engine.evaluation.record.RiderActor;

import java.util.List;

public record EvalResponse (
        List<RiderActor> riders,
        List<Actor> restaurants,
        List<Actor> customers
){}
