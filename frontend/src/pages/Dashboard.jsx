import { useState } from "react";
import axios from "../api/axios";

export default function Dashboard() {
    const [a, setA] = useState("");
    const [b, setB] = useState("");
    const [prediction, setPrediction] = useState(null);

    const predict = async () => {
        const payload = {
            features: {
                a: Number(a),
                b: Number(b),
            },
        };

        try {
            const res = await axios.post("/api/predict", payload);
            setPrediction(res.data.prediction);
        } catch (err) {
            console.error(err.response?.data || err.message);
        }
    };

    return (
        <div>
            <h2>Dashboard</h2>

            <input
                type="number"
                placeholder="a"
                value={a}
                onChange={(e) => setA(e.target.value)}
            />

            <input
                type="number"
                placeholder="b"
                value={b}
                onChange={(e) => setB(e.target.value)}
            />

            <button onClick={predict}>Run Prediction</button>

            {prediction !== null && <p>Prediction: {prediction}</p>}
        </div>
    );
}
