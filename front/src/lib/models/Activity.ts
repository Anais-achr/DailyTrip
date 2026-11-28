export interface Activity {
    id?: number;
    activityId?: number;
    name: string;
    latitude: number;
    longitude: number;
    address: string;
    openHours: string;
    awards: string;
    vegan: boolean;
    gluten: boolean;
    vegetarian: boolean;
    avgRating: number;
    priceLevel: number;
    cuisines: string[];
    phone: string;
    description: string;
    website: string;
    types: string[];
    resultType: string;
    travelTime?: string;
}