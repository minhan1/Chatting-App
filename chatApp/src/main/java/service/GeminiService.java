//package service;
//
//import com.google.cloud.vertexai.VertexAI;
//import com.google.cloud.vertexai.api.GenerateContentResponse;
//import com.google.cloud.vertexai.generativeai.GenerativeModel;
//import com.google.cloud.vertexai.generativeai.ResponseHandler;
//
//import java.io.IOException;
//
//public class GeminiService {
//
//    // IMPORTANT: Replace these with your actual Google Cloud Project details
//    private static final String PROJECT_ID = "your-gcp-project-id";
//    private static final String LOCATION = "your-gcp-location"; // e.g., "us-central1"
//    private static final String MODEL_NAME = "gemini-pro";
//
//    public String generateResponse(String textPrompt) {
//        try (VertexAI vertexAi = new VertexAI(PROJECT_ID, LOCATION)) {
//            GenerativeModel model = new GenerativeModel(MODEL_NAME, vertexAi);
//            
//            // Generate a response
//            GenerateContentResponse response = model.generateContent(textPrompt);
//            
//            // Extract the text from the response
//            return ResponseHandler.getText(response);
//            
//        } catch (IOException e) {
//            e.printStackTrace();
//            return "Sorry, I encountered an error trying to connect to my brain. Please try again later.";
//        }
//    }
//}

package service;

import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseHandler;

import java.io.IOException;

public class GeminiService {

    // TODO: Replace these with your actual Google Cloud Project details
    private static final String PROJECT_ID = "your-gcp-project-id";   // e.g. "my-project-123"
    private static final String LOCATION = "us-central1";             // most Gemini models use this
    private static final String MODEL_NAME = "gemini-pro";

    public String generateResponse(String textPrompt) {
        try (VertexAI vertexAi = new VertexAI(PROJECT_ID, LOCATION)) {
            GenerativeModel model = new GenerativeModel(MODEL_NAME, vertexAi);

            // Generate AI response
            GenerateContentResponse response = model.generateContent(textPrompt);

            // Extract response text safely
            String text = ResponseHandler.getText(response);
            return (text != null && !text.isEmpty()) ? text : "🤖 Sorry, I couldn't generate a response.";
        } catch (IOException e) {
            e.printStackTrace();
            return "⚠️ Sorry, AI service is unavailable right now.";
        }
    }
}

