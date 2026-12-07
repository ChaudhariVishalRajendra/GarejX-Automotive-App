require("dotenv").config();
const mongoose = require("mongoose");
const Brand = require("./src/models/Brand");
const VehicleModel = require("./src/models/VehicleModel");

const CATALOG = [
  {
    code: "MARUTI",
    name: "Maruti Suzuki",
    logoUrl: "https://www.carlogos.org/car-logos/suzuki-logo-2001.png",
    order: 1,
    models: [
      { name: "Alto 800", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL"] },
      { name: "Alto K10", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "S-Presso", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Celerio", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Wagon R", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Ignis", bodyType: "Hatchback", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Swift", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Baleno", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Dzire", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Ciaz", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Fronx", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Brezza", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Grand Vitara", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG", "HYBRID"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Jimny", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Ertiga", bodyType: "MUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "XL6", bodyType: "MUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Invicto", bodyType: "MUV", supportedFuelTypes: ["PETROL", "HYBRID"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Eeco", bodyType: "MUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL"] },
      { name: "Ritz", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] }
    ]
  },
  {
    code: "HYUNDAI",
    name: "Hyundai",
    logoUrl: "https://www.carlogos.org/car-logos/hyundai-logo-2011.png",
    order: 2,
    models: [
      { name: "Santro", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Grand i10 Nios", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "i20", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "i20 N Line", bodyType: "Hatchback", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Aura", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Verna", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Exter", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Venue", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Venue N Line", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Creta", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Creta N Line", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Alcazar", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Tucson", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Kona Electric", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Ioniq 5", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "TATA",
    name: "Tata Motors",
    logoUrl: "https://www.carlogos.org/car-logos/tata-logo-2000.png",
    order: 3,
    models: [
      { name: "Tiago", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Tiago EV", bodyType: "Hatchback", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Tiago NRG", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Tigor", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Tigor EV", bodyType: "Sedan", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Altroz", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Punch", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Punch EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Nexon", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Nexon EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Curvv", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Curvv EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Harrier", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Safari", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Hexa", bodyType: "MUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "MAHINDRA",
    name: "Mahindra",
    logoUrl: "https://www.carlogos.org/car-logos/mahindra-logo-2021.png",
    order: 4,
    models: [
      { name: "Bolero", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Bolero Neo", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Bolero Neo Plus", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "XUV 3XO", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "XUV300", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "XUV400 EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Thar", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Thar Roxx", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Scorpio Classic", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Scorpio-N", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "XUV700", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "XUV500", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Marazzo", bodyType: "MUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "BE 6", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "XEV 9e", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "TOYOTA",
    name: "Toyota",
    logoUrl: "https://www.carlogos.org/car-logos/toyota-logo-2020.png",
    order: 5,
    models: [
      { name: "Glanza", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Urban Cruiser Taisor", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Rumion", bodyType: "MUV", supportedFuelTypes: ["PETROL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Urban Cruiser Hyryder", bodyType: "SUV", supportedFuelTypes: ["PETROL", "CNG", "HYBRID"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Innova Crysta", bodyType: "MUV", supportedFuelTypes: ["DIESEL", "PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Innova Hycross", bodyType: "MUV", supportedFuelTypes: ["PETROL", "HYBRID"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Fortuner", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Fortuner Legender", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Hilux", bodyType: "Pickup", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Camry", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "HYBRID"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Vellfire", bodyType: "MUV", supportedFuelTypes: ["HYBRID"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Etios", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Corolla Altis", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "HONDA",
    name: "Honda",
    logoUrl: "https://www.carlogos.org/car-logos/honda-logo-2000.png",
    order: 6,
    models: [
      { name: "Brio", bodyType: "Hatchback", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Jazz", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Amaze", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "WR-V", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "City", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "City e:HEV", bodyType: "Sedan", supportedFuelTypes: ["HYBRID"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Elevate", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Civic", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "CR-V", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "BR-V", bodyType: "MUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "KIA",
    name: "Kia",
    logoUrl: "https://www.carlogos.org/car-logos/kia-logo-2021.png",
    order: 7,
    models: [
      { name: "Sonet", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Syros", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Seltos", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Carens", bodyType: "MUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Carnival", bodyType: "MUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "EV6", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "EV9", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "VOLKSWAGEN",
    name: "Volkswagen",
    logoUrl: "https://www.carlogos.org/car-logos/volkswagen-logo-2019.png",
    order: 8,
    models: [
      { name: "Polo", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Ameo", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Vento", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Virtus", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Taigun", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Tiguan", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Jetta", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "SKODA",
    name: "Skoda",
    logoUrl: "https://www.carlogos.org/car-logos/skoda-logo-2023.png",
    order: 9,
    models: [
      { name: "Fabia", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Rapid", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Kylaq", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Kushaq", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Slavia", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Octavia", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Superb", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Kodiaq", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "MG",
    name: "MG (Morris Garages)",
    logoUrl: "https://www.carlogos.org/car-logos/mg-logo-2021.png",
    order: 10,
    models: [
      { name: "Comet EV", bodyType: "Hatchback", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Windsor EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Astor", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Hector", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Hector Plus", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "ZS EV", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Gloster", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "RENAULT",
    name: "Renault",
    logoUrl: "https://www.carlogos.org/car-logos/renault-logo-2021.png",
    order: 11,
    models: [
      { name: "Kwid", bodyType: "Hatchback", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Triber", bodyType: "MUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Kiger", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Duster", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Lodgy", bodyType: "MUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "Captur", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] }
    ]
  },
  {
    code: "FORD",
    name: "Ford",
    logoUrl: "https://www.carlogos.org/car-logos/ford-logo-2017.png",
    order: 12,
    models: [
      { name: "Figo", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Aspire", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL", "CNG"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Freestyle", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL"] },
      { name: "EcoSport", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Endeavour", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Fiesta", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "NISSAN",
    name: "Nissan",
    logoUrl: "https://www.carlogos.org/car-logos/nissan-logo-2020.png",
    order: 13,
    models: [
      { name: "Magnite", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "X-Trail", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Kicks", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Sunny", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Micra", bodyType: "Hatchback", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Terrano", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] }
    ]
  },
  {
    code: "JEEP",
    name: "Jeep",
    logoUrl: "https://www.carlogos.org/car-logos/jeep-logo-1993.png",
    order: 14,
    models: [
      { name: "Compass", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Meridian", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Wrangler", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Grand Cherokee", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "CITROEN",
    name: "Citroen",
    logoUrl: "https://www.carlogos.org/car-logos/citroen-logo-2022.png",
    order: 15,
    models: [
      { name: "C3", bodyType: "Hatchback", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "eC3", bodyType: "Hatchback", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "C3 Aircross", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "Basalt", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["MANUAL", "AUTOMATIC"] },
      { name: "C5 Aircross", bodyType: "SUV", supportedFuelTypes: ["DIESEL"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "BMW",
    name: "BMW",
    logoUrl: "https://www.carlogos.org/car-logos/bmw-logo-2020.png",
    order: 16,
    models: [
      { name: "2 Series Gran Coupe", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "3 Series", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "5 Series", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "7 Series", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "X1", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "X3", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "X5", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "iX1", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "MERCEDES",
    name: "Mercedes-Benz",
    logoUrl: "https://www.carlogos.org/car-logos/mercedes-benz-logo-2011.png",
    order: 17,
    models: [
      { name: "A-Class Limousine", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "C-Class", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "E-Class", bodyType: "Sedan", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "GLA", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "GLC", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "GLE", bodyType: "SUV", supportedFuelTypes: ["PETROL", "DIESEL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "EQB", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  },
  {
    code: "AUDI",
    name: "Audi",
    logoUrl: "https://www.carlogos.org/car-logos/audi-logo-2016.png",
    order: 18,
    models: [
      { name: "A4", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "A6", bodyType: "Sedan", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Q3", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Q5", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Q7", bodyType: "SUV", supportedFuelTypes: ["PETROL"], supportedTransmissions: ["AUTOMATIC"] },
      { name: "Q8 e-tron", bodyType: "SUV", supportedFuelTypes: ["ELECTRIC"], supportedTransmissions: ["AUTOMATIC"] }
    ]
  }
];

async function syncCatalog() {
  const mongoUri = process.env.MONGODB_URI || process.env.MONGO_URI;
  if (!mongoUri) {
    throw new Error("MONGODB_URI missing in .env");
  }
  await mongoose.connect(mongoUri);
  console.log("Connected to MongoDB for catalog sync...");

  let totalBrands = 0;
  let totalModelsUpserted = 0;

  for (const entry of CATALOG) {
    let brand = await Brand.findOne({ code: entry.code });
    if (!brand) {
      brand = await Brand.create({
        name: entry.name,
        code: entry.code,
        logoUrl: entry.logoUrl,
        country: "India",
        order: entry.order
      });
    } else {
      brand.order = entry.order;
      brand.logoUrl = entry.logoUrl;
      await brand.save();
    }
    totalBrands += 1;

    for (let i = 0; i < entry.models.length; i++) {
      const m = entry.models[i];
      await VehicleModel.findOneAndUpdate(
        { brand: brand._id, name: m.name },
        {
          $set: {
            brand: brand._id,
            brandName: brand.name,
            name: m.name,
            bodyType: m.bodyType,
            imageUrl: brand.logoUrl,
            supportedFuelTypes: m.supportedFuelTypes,
            supportedTransmissions: m.supportedTransmissions,
            order: i + 1
          }
        },
        { upsert: true, new: true }
      );
      totalModelsUpserted += 1;
    }
  }

  const finalBrands = await Brand.countDocuments();
  const finalModels = await VehicleModel.countDocuments();
  console.log(`Synced ${totalBrands} brands and ${totalModelsUpserted} models cleanly.`);
  console.log(`Live DB Totals -> Brands: ${finalBrands}, Models: ${finalModels}`);
  process.exit(0);
}

syncCatalog().catch((err) => {
  console.error("Catalog sync failed:", err);
  process.exit(1);
});
