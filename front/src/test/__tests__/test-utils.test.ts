import { describe, it, expect } from 'vitest'
import { TestUtils } from '../test-utils'

describe('TestUtils', () => {
  describe('createMockActivity', () => {
    it('should create a mock activity with default values', () => {
      const activity = TestUtils.createMockActivity()
      
      expect(activity.id).toBe(1)
      expect(activity.name).toBe('Test Activity')
      expect(activity.latitude).toBe(48.8566)
      expect(activity.longitude).toBe(2.3522)
      expect(activity.address).toBe('Test Address')
      expect(activity.openHours).toBe('9h-18h')
      expect(activity.travelTime).toBe('15min')
      expect(activity.description).toBe('Test description')
      expect(activity.avgRating).toBe(4.5)
      expect(activity.types).toEqual(['restaurant'])
    })

    it('should override default values when provided', () => {
      const activity = TestUtils.createMockActivity({
        name: 'Custom Activity',
        types: ['historical'],
        avgRating: 5.0
      })
      
      expect(activity.name).toBe('Custom Activity')
      expect(activity.types).toEqual(['historical'])
      expect(activity.avgRating).toBe(5.0)
      expect(activity.id).toBe(1) // Default value
    })
  })

  describe('createMockSuggestion', () => {
    it('should create a mock suggestion with default values', () => {
      const suggestion = TestUtils.createMockSuggestion()
      
      expect(suggestion.id).toBe(1)
      expect(suggestion.name).toBe('Test Suggestion')
      expect(suggestion.latitude).toBe(48.8566)
      expect(suggestion.longitude).toBe(2.3522)
      expect(suggestion.address).toBe('Test Address')
      expect(suggestion.openHours).toBe('9h-18h')
      expect(suggestion.description).toBe('Test description')
      expect(suggestion.avgRating).toBe(4.5)
      expect(suggestion.types).toEqual(['restaurant'])
    })

    it('should override default values when provided', () => {
      const suggestion = TestUtils.createMockSuggestion({
        name: 'Custom Suggestion',
        types: ['historical'],
        avgRating: 3.0
      })
      
      expect(suggestion.name).toBe('Custom Suggestion')
      expect(suggestion.types).toEqual(['historical'])
      expect(suggestion.avgRating).toBe(3.0)
      expect(suggestion.id).toBe(1) // Default value
    })
  })
})
