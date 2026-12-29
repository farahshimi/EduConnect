from services_client import fetch_data


async def get_offres(authorization=None):

    return await fetch_data(
        "/internship-service/api/offres",
        authorization
    )