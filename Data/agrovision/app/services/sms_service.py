import os
import logging
from typing import Dict, Any, Optional
from datetime import datetime, timezone
import httpx
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.report import SMSNotification

logger = logging.getLogger("agrovision.sms")

class SMSService:
    def compose_diagnosis_sms(
        self,
        farmer_name: str,
        phone_number: str,
        crop_type: str,
        crop_stage: str,
        condition_display_name: str,
        confidence_percent: float,
        severity: str,
        chemical_treatment: Optional[str] = None,
        dosage: Optional[str] = None,
        organic_treatment: Optional[str] = None,
        soil_n: float = 80.0,
        soil_p: float = 40.0,
        soil_k: float = 45.0,
        soil_ph: float = 6.7,
        moisture: float = 48.0,
        rec_n: float = 80.0,
        rec_p: float = 40.0,
        rec_k: float = 45.0,
        rec_ph: float = 6.7,
        rec_moisture: float = 50.0,
        temperature: float = 26.0,
        humidity: float = 70.0,
        rainfall: float = 0.0,
        optimal_temp: float = 25.0,
        optimal_humidity: float = 68.0,
        spray_window: str = "Morning spray window",
        phi_days: int = 14,
    ) -> str:
        """
        Builds a structured SMS advisory message for Indian farmers with Current vs Recommended telemetry.
        """
        chem_summary = f"{chemical_treatment} ({dosage})" if chemical_treatment else "Maintain organic surveillance"
        phi_msg = f"{phi_days} Days PHI" if phi_days > 0 else "Safe to harvest"

        # Telemetry Status badges
        n_status = "Optimal" if abs(soil_n - rec_n) <= 15 else ("Low" if soil_n < rec_n else "High")
        p_status = "Optimal" if abs(soil_p - rec_p) <= 10 else ("Low" if soil_p < rec_p else "High")
        k_status = "Optimal" if abs(soil_k - rec_k) <= 10 else ("Low" if soil_k < rec_k else "High")
        ph_status = "Optimal" if abs(soil_ph - rec_ph) <= 0.6 else ("Acidic" if soil_ph < rec_ph else "Alkaline")
        moist_status = "Optimal" if abs(moisture - rec_moisture) <= 15 else ("Dry" if moisture < rec_moisture else "Wet")

        sms_lines = [
            "================================",
            "🌾 [AGROVISION KISAN SEVA ALERTS]",
            "================================",
            f"Kisan: {farmer_name} | Mob: {phone_number}",
            f"Fasal: {crop_type} ({crop_stage})",
            f"Nidan: {condition_display_name}",
            f"Vishwas: {confidence_percent:.1f}% | Gambhirta: {severity}",
            "--------------------------------",
            "📊 MITTI POSHAK TATVA (CURRENT vs REC):",
            f"• N: {soil_n:.1f} kg/ha (Rec: {rec_n:.1f}) [{n_status}]",
            f"• P: {soil_p:.1f} kg/ha (Rec: {rec_p:.1f}) [{p_status}]",
            f"• K: {soil_k:.1f} kg/ha (Rec: {rec_k:.1f}) [{k_status}]",
            f"• Mitti pH: {soil_ph:.1f} (Rec: {rec_ph:.1f}) [{ph_status}]",
            f"• Nami: {moisture:.1f}% (Rec: {rec_moisture:.1f}%) [{moist_status}]",
            "--------------------------------",
            "🌦️ MAUSAM REPORT (LIVE vs ANUKOOL):",
            f"• Taapman: {temperature:.1f}C (Ideal: {optimal_temp:.1f}C)",
            f"• Aadrata: {humidity:.1f}% (Ideal: {optimal_humidity:.1f}%)",
            f"• Varsha: {rainfall:.1f}mm",
            "--------------------------------",
            "💊 UPAAY & CHHIDKAW ADVISORY:",
            f"• Dawa: {chem_summary}",
            f"• Jaivik: {organic_treatment or 'Neem Oil 1500 ppm @ 5ml/L'}",
            f"• Mausam Khidki: {spray_window.split('(')[0].strip()}",
            f"• Katai Suraksha (PHI): {phi_msg}",
            "--------------------------------",
            "📞 KVK / Kisan Call Center Toll-Free: 1800-180-1551",
            "================================",
        ]
        return "\n".join(sms_lines)

    async def dispatch_sms(
        self,
        db: AsyncSession,
        report_id: Optional[str],
        farmer_id: Optional[str],
        phone_number: str,
        message_text: str,
    ) -> SMSNotification:
        """
        Persists the SMS dispatch to the database and attempts cellular delivery if gateway configured.
        """
        clean_phone = phone_number.strip() if phone_number else "9382657200"
        # Sanitize 10-digit Indian phone
        if clean_phone.startswith("+91"):
            clean_phone = clean_phone[3:]
        clean_phone = clean_phone.replace(" ", "").replace("-", "")

        status = "SENT"

        # Check for cellular gateway configuration (e.g. Fast2SMS Quick SMS API)
        api_key = os.getenv("FAST2SMS_API_KEY")
        if api_key:
            try:
                # Fast2SMS Quick SMS delivery
                url = "https://www.fast2sms.com/dev/bulkV2"
                payload = {
                    "route": "q",
                    "message": message_text[:160],  # SMS chunk
                    "language": "english",
                    "flash": 0,
                    "numbers": clean_phone,
                }
                headers = {
                    "authorization": api_key,
                    "Content-Type": "application/json",
                }
                async with httpx.AsyncClient(timeout=5.0) as client:
                    resp = await client.post(url, json=payload, headers=headers)
                    if resp.status_code == 200:
                        logger.info(f"Cellular SMS transmitted via Fast2SMS to {clean_phone}")
                        status = "DELIVERED"
                    else:
                        logger.warning(f"Fast2SMS response: {resp.text}")
            except Exception as e:
                logger.warning(f"Cellular SMS gateway attempt error: {e}")

        notification = SMSNotification(
            report_id=report_id,
            farmer_id=farmer_id,
            phone_number=clean_phone,
            message_text=message_text,
            status=status,
            sent_at=datetime.now(timezone.utc),
        )
        db.add(notification)
        await db.flush()
        logger.info(f"SMS dispatch recorded for {clean_phone} (Report: {report_id})")
        return notification

sms_service = SMSService()
