package dev.tenacity.event.impl.render;

import dev.tenacity.event.api.Event;
import dev.tenacity.utils.vector.Vector2f;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public final class LookEvent implements Event {
    private Vector2f rotation;
}
