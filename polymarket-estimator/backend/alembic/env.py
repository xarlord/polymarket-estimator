# Alembic Environment File
# Used by alembic to get the database URL and other settings

import sys
from pathlib import Path

# Add the project root to the path
project_root = Path(__file__).parent.parent
sys.path.insert(0, str(project_root))

from app.core.config import get_settings
from app.core.database import Base

settings = get_settings()

# Alembic Config
def get_database_url():
    """Get the database URL from settings."""
    return settings.database_url

# this is the MetaData object for your models
target_metadata = Base.metadata

# Set the SQLAlchemy URL
sqlalchemy.url = get_database_url()

# Interpret the config file for Python logging
if hasattr(settings, 'config_file'):
    from logging.config import fileConfig
    fileConfig(settings.config_file)
