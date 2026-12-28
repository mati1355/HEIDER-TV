import os
import secrets
from datetime import datetime, timedelta, timezone
from fastapi import FastAPI, Depends, HTTPException
from fastapi.security import OAuth2PasswordBearer
from pydantic import BaseModel
from sqlalchemy import create_engine, Column, Integer, String, Boolean, DateTime
from sqlalchemy.orm import declarative_base, sessionmaker, Session
from passlib.context import CryptContext
import jwt

SECRET_KEY = os.environ.get("HEIDER_JWT_SECRET")
if not SECRET_KEY:
    raise RuntimeError("Falta la variable de entorno HEIDER_JWT_SECRET")

DATABASE_URL = os.environ.get("DATABASE_URL", "sqlite:///./heider_tv.db")
ALGORITHM = "HS256"
TOKEN_EXPIRE_DAYS = 30

engine = create_engine(
    DATABASE_URL,
    connect_args={"check_same_thread": False} if "sqlite" in DATABASE_URL else {},
)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()
pwd_context = CryptContext(schemes=["argon2"], deprecated="auto")
oauth2_scheme = OAuth2PasswordBearer(tokenUrl="auth/login")

app = FastAPI(title="HEIDER TV Auth & Admin API", version="1.0.0")


class User(Base):
    __tablename__ = "users"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String, unique=True, index=True, nullable=False)
    password_hash = Column(String, nullable=False)
    is_active = Column(Boolean, default=True)
    is_admin = Column(Boolean, default=False)
    recovery_code = Column(String, nullable=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))


Base.metadata.create_all(bind=engine)


class AuthRequest(BaseModel):
    username: str
    password: str


class RecoveryConfirm(BaseModel):
    username: str
    recovery_code: str
    new_password: str


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def create_token(username: str, is_admin: bool) -> str:
    payload = {
        "sub": username,
        "admin": is_admin,
        "exp": datetime.now(timezone.utc) + timedelta(days=TOKEN_EXPIRE_DAYS),
    }
    return jwt.encode(payload, SECRET_KEY, algorithm=ALGORITHM)


def get_current_user(token: str = Depends(oauth2_scheme), db: Session = Depends(get_db)) -> User:
    try:
        payload = jwt.decode(token, SECRET_KEY, algorithms=[ALGORITHM])
        username = payload.get("sub")
    except jwt.PyJWTError:
        raise HTTPException(status_code=401, detail="Sesión inválida o expirada")
    user = db.query(User).filter(User.username == username).first()
    if not user or not user.is_active:
        raise HTTPException(status_code=403, detail="Usuario inactivo o no encontrado")
    return user


def require_admin(user: User = Depends(get_current_user)) -> User:
    if not user.is_admin:
        raise HTTPException(status_code=403, detail="Se requieren permisos de administrador")
    return user


@app.post("/auth/register", status_code=201)
def register(data: AuthRequest, db: Session = Depends(get_db)):
    if len(data.password) < 8:
        raise HTTPException(status_code=400, detail="La contraseña debe tener al menos 8 caracteres")
    username = data.username.strip().lower()
    if db.query(User).filter(User.username == username).first():
        raise HTTPException(status_code=409, detail="El usuario ya existe")

    is_first_user = db.query(User).count() == 0
    user = User(
        username=username,
        password_hash=pwd_context.hash(data.password),
        is_active=True,
        is_admin=is_first_user,
    )
    db.add(user)
    db.commit()
    return {"message": "Usuario creado correctamente", "is_admin": user.is_admin}


@app.post("/auth/login")
def login(data: AuthRequest, db: Session = Depends(get_db)):
    username = data.username.strip().lower()
    user = db.query(User).filter(User.username == username).first()
    if not user or not pwd_context.verify(data.password, user.password_hash):
        raise HTTPException(status_code=401, detail="Usuario o contraseña incorrectos")
    if not user.is_active:
        raise HTTPException(status_code=403, detail="Cuenta desactivada por el administrador")
    return {
        "access_token": create_token(user.username, user.is_admin),
        "token_type": "bearer",
        "username": user.username,
        "is_admin": user.is_admin,
    }


@app.post("/auth/recover")
def confirm_recovery(data: RecoveryConfirm, db: Session = Depends(get_db)):
    username = data.username.strip().lower()
    user = db.query(User).filter(User.username == username).first()
    if not user or not user.recovery_code or user.recovery_code != data.recovery_code:
        raise HTTPException(status_code=400, detail="Código de recuperación inválido")
    if len(data.new_password) < 8:
        raise HTTPException(status_code=400, detail="La nueva contraseña debe tener al menos 8 caracteres")
    user.password_hash = pwd_context.hash(data.new_password)
    user.recovery_code = None
    db.commit()
    return {"message": "Contraseña actualizada correctamente"}


@app.get("/admin/users")
def list_users(admin: User = Depends(require_admin), db: Session = Depends(get_db)):
    users = db.query(User).all()
    return [
        {"id": u.id, "username": u.username, "is_active": u.is_active, "is_admin": u.is_admin}
        for u in users
    ]


@app.patch("/admin/users/{user_id}/toggle")
def toggle_user(user_id: int, admin: User = Depends(require_admin), db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="Usuario no encontrado")
    user.is_active = not user.is_active
    db.commit()
    return {"username": user.username, "is_active": user.is_active}


@app.post("/admin/users/{user_id}/recovery-code")
def generate_recovery_code(user_id: int, admin: User = Depends(require_admin), db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="Usuario no encontrado")
    code = secrets.token_hex(4).upper()
    user.recovery_code = code
    db.commit()
    return {"username": user.username, "recovery_code": code}
