import os
import uvicorn
import pandas as pd
from typing import List, Optional
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from datasets import Dataset
from ragas import evaluate
from ragas.metrics import faithfulness, answer_relevancy, context_precision

app = FastAPI(title="CaseMind Ragas Evaluation Service")

# Metric mapping
METRICS = [faithfulness, answer_relevancy, context_precision]

class EvaluationSample(BaseModel):
    question: str
    answer: str
    contexts: List[str]
    ground_truth: Optional[str] = None

class BatchEvaluationRequest(BaseModel):
    samples: List[EvaluationSample]

class EvaluationResult(BaseModel):
    faithfulness: float
    answer_relevancy: float
    context_precision: float

@app.get("/health")
async def health_check():
    return {"status": "healthy"}

@app.post("/evaluate")
async def evaluate_rag(request: BatchEvaluationRequest):
    if not request.samples:
        raise HTTPException(status_code=400, detail="No samples provided")

    try:
        # Check for OpenAI API Key (req by ragas)
        if not os.getenv("OPENAI_API_KEY"):
            raise HTTPException(status_code=500, detail="OPENAI_API_KEY not configured in evaluation service")

        # Convert to Ragas format
        data = {
            "question": [s.question for s in request.samples],
            "answer": [s.answer for s in request.samples],
            "contexts": [s.contexts for s in request.samples],
            "ground_truth": [s.ground_truth if s.ground_truth else "" for s in request.samples]
        }

        dataset = Dataset.from_dict(data)
        
        # Run evaluation
        results = evaluate(
            dataset=dataset,
            metrics=METRICS
        )

        # Process results
        df = results.to_pandas()
        # Handle NaN values to ensure JSON compliance
        df = df.fillna(0.0)
        
        return {
            "scores": df.to_dict(orient="records")
        }

    except Exception as e:
        print(f"Evaluation error: {str(e)}")
        raise HTTPException(status_code=500, detail=str(e))

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)
