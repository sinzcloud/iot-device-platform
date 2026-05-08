# -*- coding: utf-8 -*-
"""签名、摘要、验签工具。"""
from __future__ import annotations

import base64
import hashlib
import hmac
from pathlib import Path
from typing import Optional

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding


def sha256_hex(data: bytes | str) -> str:
    """计算 SHA256 十六进制摘要。"""
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hashlib.sha256(data).hexdigest()


def hmac_sha256_hex(secret: str, message: str) -> str:
    """使用 deviceSecret 对消息做 HMAC-SHA256 签名。"""
    return hmac.new(secret.encode("utf-8"), message.encode("utf-8"), hashlib.sha256).hexdigest()


def verify_rsa_signature(public_key_pem: str | Path, data: bytes, signature_base64: str) -> bool:
    """验证 RSA-SHA256 签名，签名格式为 Base64。"""
    try:
        key_bytes = Path(public_key_pem).read_bytes() if isinstance(public_key_pem, Path) else public_key_pem.encode("utf-8")
        public_key = serialization.load_pem_public_key(key_bytes)
        signature = base64.b64decode(signature_base64)
        public_key.verify(signature, data, padding.PKCS1v15(), hashes.SHA256())
        return True
    except Exception:
        return False


def load_optional_text(path: Optional[str]) -> Optional[str]:
    """读取可选文本文件。"""
    if not path:
        return None
    p = Path(path)
    if not p.exists():
        return None
    return p.read_text(encoding="utf-8")
