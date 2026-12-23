/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.accounts.types.CrackedAccount;
import meteordevelopment.meteorclient.systems.accounts.types.MicrosoftAccount;
import meteordevelopment.meteorclient.systems.accounts.types.SessionAccount;
import meteordevelopment.meteorclient.systems.accounts.types.TheAlteningAccount;
import meteordevelopment.meteorclient.utils.misc.NbtException;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Accounts extends System<Accounts> implements Iterable<Account<?>> {
    private List<Account<?>> accounts = new ArrayList<>();

    public Accounts() {
        super("accounts");
    }

    public static Accounts get() {
        return Systems.get(Accounts.class);
    }

    public void add(Account<?> account) {
        accounts.add(account);
        save();
    }

    public boolean exists(Account<?> account) {
        return accounts.contains(account);
    }

    public void remove(Account<?> account) {
        if (accounts.remove(account)) {
            save();
        }
    }

    public int size() {
        return accounts.size();
    }

    @Override
    public @NonNull Iterator<Account<?>> iterator() {
        return accounts.iterator();
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public Accounts fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Account<?> account : accounts) {
            JsonObject a = account.toJson();
            if (a != null) arr.add(a);
        }
        json.add("accounts", arr);
        return json;
    }

    @Override
    public Accounts fromJson(JsonObject json) {
        MeteorExecutor.execute(() -> {
            List<Account<?>> list = new ArrayList<>();
            if (json != null && json.has("accounts") && json.get("accounts").isJsonArray()) {
                for (JsonElement el : json.getAsJsonArray("accounts")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject t = el.getAsJsonObject();
                    if (!t.has("type")) continue;
                    try {
                        AccountType type = AccountType.valueOf(t.get("type").getAsString());
                        Account<?> account = switch (type) {
                            case Cracked -> new CrackedAccount(null).fromJson(t);
                            case Microsoft -> new MicrosoftAccount(null).fromJson(t);
                            case TheAltening -> new TheAlteningAccount(null).fromJson(t);
                            case Session -> new SessionAccount(null).fromJson(t);
                        };
                        if (account != null) list.add(account);
                    } catch (Throwable ignored) {}
                }
            }
            accounts = list;
        });
        return this;
    }
}
