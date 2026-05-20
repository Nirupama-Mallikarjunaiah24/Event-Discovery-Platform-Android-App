// test_mongo.js
import { MongoClient } from "mongodb";

const uri = "mongodb+srv://nmallika_db_user:<PASSWORD>@cluster0.dwmerap.mongodb.net/?appName=Cluster0";
const client = new MongoClient(uri);

async function run() {
  try {
    await client.connect();
    console.log("✅ Connected to MongoDB successfully!");

    const db = client.db("hw3");
    const collection = db.collection("favorites");

    const result = await collection.insertOne({ test: "connection works!" });
    console.log("✅ Test document inserted:", result.insertedId);

    const docs = await collection.find({}).toArray();
    console.log("📄 Documents in collection:", docs);
  } catch (err) {
    console.error("❌ Connection failed:", err);
  } finally {
    await client.close();
  }
}

run();
