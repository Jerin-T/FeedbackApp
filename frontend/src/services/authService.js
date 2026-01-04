import api from "../api/axios";

export const login = async (username, password) => {
    const res = await api.post("/auth/login", {
        username,
        password,
    });

    return res.data; // { token: "..." }
};

export const register = async (username, password) => {
    const res = await api.post("/auth/register", {
        username,
        password,
    });
    return res.data;
};
