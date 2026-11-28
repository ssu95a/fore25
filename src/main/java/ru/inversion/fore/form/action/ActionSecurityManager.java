package ru.inversion.fore.form.action;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.sec.JInvSecurityService;

/** Resolves grants for explicitly supplied local registries on the calling UI thread. */
public final class ActionSecurityManager {
    private final Consumer<Map<Integer, Boolean>> provider;
    private boolean resolving;

    public ActionSecurityManager() {
        this(grants -> JInvSecurityService.isCanAccessList(BaseApp.APP().getCommonTaskContext(), grants));
    }

    /** The provider replaces each null request value with its decision. */
    public ActionSecurityManager(Consumer<Map<Integer, Boolean>> provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    public void resolve(Iterable<ActionMap> localMaps) {
        var maps = Collections.newSetFromMap(new IdentityHashMap<ActionMap, Boolean>());
        var actions = new IdentityHashMap<ForeAction, ForeAction.Grant>();
        for (ActionMap map : localMaps) {
            if (map != null && maps.add(map)) {
                map.forEachLocal((key, action) -> {
                    if (action.getGrantId() != null) {
                        actions.putIfAbsent(action, null);
                    }
                });
            }
        }
        if (actions.isEmpty()) {
            return;
        }
        actions.replaceAll((action, previous) -> action.invalidatePermission());
        if (resolving) {
            actions.keySet().forEach(ForeAction::publishPermission);
            throw new IllegalStateException("Reentrant action permission resolution");
        }
        resolving = true;
        try {
            var grants = new LinkedHashMap<Integer, Boolean>();
            actions.forEach((action, grant) -> {
                if (!action.registeredWithin(maps)) {
                    throw new IllegalStateException("Protected action is registered outside the supplied form scope");
                }
                grants.put(grant.id(), null);
            });
            var response = new LinkedHashMap<>(grants);
            provider.accept(response);
            if (!response.keySet().equals(grants.keySet())) {
                throw new IllegalStateException("Unexpected action grant response keys");
            }
            for (Object decision : response.values()) {
                if (!(decision instanceof Boolean)) {
                    throw new IllegalStateException("Missing or invalid action grant decision");
                }
            }
            actions.forEach((action, grant) -> action.resolvePermission(grant, response.get(grant.id())));
        } finally {
            resolving = false;
            actions.keySet().forEach(ForeAction::publishPermission);
        }
    }
}
